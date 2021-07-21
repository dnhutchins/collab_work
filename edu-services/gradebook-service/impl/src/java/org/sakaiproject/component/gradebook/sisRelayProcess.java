package org.sakaiproject.component.gradebook;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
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
import java.net.URI;
import java.nio.charset.Charset;
import java.security.PrivateKey;
import java.security.Security;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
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
import org.json.JSONException;
import org.json.JSONObject;
import org.sakaiproject.component.cover.ServerConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * the original use is to sign, encrypt, write gradefiles and "ping" a relay server for conveyance
 * to student records system
 */
public class sisRelayProcess {

  protected String filename = null;
  protected ByteArrayOutputStream byteArrayOutputStream = null;

  private static final Logger logger = LoggerFactory.getLogger(sisRelayProcess.class);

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
      final X509Certificate collabCert;
      try (InputStream collabIn =
          new FileInputStream(
              ServerConfigurationService.getString("gradebook.sisexport.sign.certfile"))) {
        collabCert = loadCertificate(collabIn);
      }

      // SIS cert
      final X509Certificate sisCert;
      try (InputStream sisIn =
          new FileInputStream(
              ServerConfigurationService.getString("gradebook.sisexport.encrypt.certfile"))) {
        sisCert = loadCertificate(sisIn);
      }

      // read private key
      final PrivateKey privateKey;
      try (FileReader pkeyr =
              new FileReader(
                  ServerConfigurationService.getString("gradebook.sisexport.sign.keyfile"));
          BufferedReader br = new BufferedReader(pkeyr);
          PEMParser pp = new PEMParser(br)) {
        final PEMKeyPair keyPair = (PEMKeyPair) pp.readObject();
        privateKey = new JcaPEMKeyConverter().getKeyPair(keyPair).getPrivate();
      }

      Properties props = System.getProperties();
      Session session = Session.getDefaultInstance(props, null);

      // create mime message
      MimeBodyPart msg = new MimeBodyPart();

      // Unenc test for boomi
      String clearGradesForBoomi = new String(byteArrayOutputStream.toByteArray());

      msg.setText(clearGradesForBoomi);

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
      File encryptedFile =
          new File(
              ServerConfigurationService.getString("gradebook.sisexport.outdir")
                  + File.separator
                  + filename
                  + ".enc");
      try (FileOutputStream outfile = new FileOutputStream(encryptedFile)) {
        outfile.write(clearGradesForBoomi.getBytes(Charset.forName("UTF-8")));
      }
      // try (FileOutputStream outfile = new FileOutputStream(encryptedFile)) {
      //  encryptedPart.writeTo(outfile);
      // }

      boolean isRestMethod =
          "rest".equals(ServerConfigurationService.getString("gradebook.sisexport.method", "rest"));
      if (isRestMethod) {
        logger.debug("Attempting SIS rest export for file '{}'", filename);
        String scheme = ServerConfigurationService.getString("gradebook.sisexport.rest.scheme", "");
        String host = ServerConfigurationService.getString("gradebook.sisexport.rest.host", "");
        int port = ServerConfigurationService.getInt("gradebook.sisexport.rest.port", -1);
        String path = ServerConfigurationService.getString("gradebook.sisexport.rest.path", "");
        if (StringUtils.isEmpty(scheme)
            || StringUtils.isEmpty(host)
            || port == -1
            || StringUtils.isEmpty(path)) {
          logger.error("Could not determine where to send rest request for SIS export");
          return false;
        }
        String apiKey = ServerConfigurationService.getString("gradebook.sisexport.rest.api", "");
        if (StringUtils.isEmpty(apiKey)) {
          logger.error("Could not determine API key for SIS export rest request");
          return false;
        }
        CloseableHttpClient client = HttpClients.createDefault();
        URI uri =
            new URIBuilder().setScheme(scheme).setHost(host).setPort(port).setPath(path).build();
        HttpPost request = new HttpPost(uri);
        JSONObject json = new JSONObject();
        json.put("fileName", encryptedFile.getName());
        json.put("fileContent", Base64.getEncoder().encodeToString(clearGradesForBoomi.getBytes()));
        // .encodeToString(Files.readAllBytes(Paths.get(encryptedFile.getAbsolutePath()))));
        StringEntity postData = new StringEntity(json.toString());
        request.setEntity(postData);
        request.addHeader("X-API-KEY", apiKey);
        request.setHeader("Content-Type", "application/json");
        CloseableHttpResponse response = client.execute(request);
        int statusCode = response.getStatusLine().getStatusCode();
        if (200 != statusCode) {
          String responseString = EntityUtils.toString(response.getEntity());
          try {
            JSONObject responseJson = new JSONObject(responseString);
            logger.error(
                "Received a '{}' response from server with JSON '{}' when attempting SIS rest export",
                statusCode,
                responseJson.toString());
          } catch (JSONException ex) {
            logger.error(
                "Received a '{}' non-JSON response from server when attempting SIS rest export: '{}'",
                statusCode,
                responseString);
          }
          return false;
        } else {
          logger.info("SIS export success");
        }
        client.close();
      } else {
        logger.debug("Attempting SIS udp export for file '{}'", filename);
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
      }

      // success
      logger.debug("SIS export for '{}' succeeded", filename);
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
