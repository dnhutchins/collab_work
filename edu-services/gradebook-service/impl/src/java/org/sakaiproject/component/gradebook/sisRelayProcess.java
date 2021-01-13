package org.sakaiproject.component.gradebook;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.security.PrivateKey;
import java.security.Security;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSAlgorithm;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoGeneratorBuilder;
import org.bouncycastle.cms.jcajce.JceCMSContentEncryptorBuilder;
import org.bouncycastle.cms.jcajce.JceKeyTransRecipientInfoGenerator;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.mail.smime.SMIMEEnvelopedGenerator;
import org.bouncycastle.mail.smime.SMIMEException;
import org.bouncycastle.mail.smime.SMIMESignedGenerator;
import org.bouncycastle.openssl.PEMKeyPair;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.util.Store;
import org.sakaiproject.component.cover.ServerConfigurationService;

/**
 * the original use is to sign, encrypt, write gradefiles and "ping" a relay server for conveyance
 * to student records system
 */
public class sisRelayProcess {

  protected String filename = null;
  protected ByteArrayOutputStream byteArrayOutputStream = null;

  private static final Log logger = LogFactory.getLog(sisRelayProcess.class);

  private static X509Certificate loadCertificate(final InputStream in)
      throws CertificateException, FileNotFoundException {
    final CertificateFactory factory = CertificateFactory.getInstance("X.509");
    final X509Certificate cert = (X509Certificate) factory.generateCertificate(in);
    return cert;
  }

  public sisRelayProcess() {}

  public boolean process() {

    if ((filename == null) || "".equals(filename)) {
      logger.error("Final grade submit relay failed. Filename cannot be empty.");
      return false;
    }
    if (byteArrayOutputStream == null) {
      logger.error("Final grade submit relay failed. Data stream is null.");
      return false;
    }

    try {
      Security.addProvider(new BouncyCastleProvider());

      // Ensure thread is using this class's class loader
      Thread.currentThread().setContextClassLoader(getClass().getClassLoader());

      // collab cert
      final InputStream collabIn =
          new FileInputStream(
              ServerConfigurationService.getString("gradebook.sisexport.sign.certfile"));
      final X509Certificate collabCert = loadCertificate(collabIn);
      collabIn.close();

      // SIS cert
      final InputStream sisIn =
          new FileInputStream(
              ServerConfigurationService.getString("gradebook.sisexport.encrypt.certfile"));
      final X509Certificate sisCert = loadCertificate(sisIn);
      sisIn.close();

      // read private key
      final FileReader pkeyr =
          new FileReader(ServerConfigurationService.getString("gradebook.sisexport.sign.keyfile"));
      final BufferedReader br = new BufferedReader(pkeyr);
      final PEMParser pp = new PEMParser(br);
      final PEMKeyPair keyPair = (PEMKeyPair) pp.readObject();
      final PrivateKey privateKey = new JcaPEMKeyConverter().getKeyPair(keyPair).getPrivate();
      pp.close();
      br.close();
      pkeyr.close();

      Properties props = System.getProperties();
      Session session = Session.getDefaultInstance(props, null);

      // create mime message
      MimeBodyPart msg = new MimeBodyPart();
      msg.setText(new String(byteArrayOutputStream.toByteArray()));

      // sign
      List certList = new ArrayList();
      certList.add(collabCert);
      Store certs = new JcaCertStore(certList);

      SMIMESignedGenerator gen = new SMIMESignedGenerator();
      gen.addSignerInfoGenerator(
          new JcaSimpleSignerInfoGeneratorBuilder()
              .setProvider("BC")
              .build("SHA1withRSA", privateKey, collabCert));
      gen.addCertificates(certs);

      MimeMultipart smime = gen.generate(msg);
      MimeMessage body = new MimeMessage(session);
      body.setContent(smime, smime.getContentType());
      body.saveChanges();

      // encrypt
      SMIMEEnvelopedGenerator encrypter = new SMIMEEnvelopedGenerator();
      encrypter.addRecipientInfoGenerator(
          new JceKeyTransRecipientInfoGenerator(sisCert).setProvider("BC"));
      MimeBodyPart encryptedPart =
          encrypter.generate(
              body,
              new JceCMSContentEncryptorBuilder(CMSAlgorithm.DES_EDE3_CBC)
                  .setProvider("BC")
                  .build());

      // write output to pickup dir
      FileOutputStream outfile =
          new FileOutputStream(
              ServerConfigurationService.getString("gradebook.sisexport.outdir")
                  + "/"
                  + filename
                  + ".enc");
      encryptedPart.writeTo(outfile);
      outfile.close();

      // pause
      Thread.sleep(ServerConfigurationService.getInt("gradebook.sisexport.relay.delay", 0));

      // ping relay
      InetAddress relayAddress =
          InetAddress.getByName(
              ServerConfigurationService.getString("gradebook.sisexport.relay.host"));
      int relayPort = ServerConfigurationService.getInt("gradebook.sisexport.relay.port", 0);
      byte[] pingData = {0};
      DatagramPacket packet =
          new DatagramPacket(pingData, pingData.length, relayAddress, relayPort);
      DatagramSocket datagramSocket = new DatagramSocket();
      datagramSocket.send(packet);

      // success
      return true;
    } catch (FileNotFoundException e) {
      logger.error("Final grade submit relay failed. Check certificate, key, and output paths.", e);
      return false;
    } catch (IOException e) {
      logger.error("Final grade submit relay failed. I/O exception.", e);
      return false;
    } catch (CertificateException
        | OperatorCreationException
        | MessagingException
        | SMIMEException
        | CMSException e) {
      logger.error("Final grade submit relay failed. Cryptographic library error.", e);
      return false;
    } catch (Exception e) {
      logger.error("Final grade submit relay failed. Unknown error.", e);
      return false;
    } finally {
      byteArrayOutputStream = null;
    }
  }

  public OutputStream getDataStream(String filename) throws IOException {
    if ((this.filename != null) && !"".equals(this.filename)) {
      throw new IOException("Final grade submit relay failed. Filename can only be set once.");
    }
    if ((filename == null) || "".equals(filename)) {
      throw new IOException("Final grade submit relay failed. Filename cannot be empty.");
    }
    this.filename = filename;
    byteArrayOutputStream = new ByteArrayOutputStream(2048);
    return (OutputStream) byteArrayOutputStream;
  }
}
