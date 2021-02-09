// Register a templates definition set named "uva".
CKEDITOR.addTemplates( 'uva',
{
	// The name of sub folder which hold the shortcut preview images of the
	// templates.
	imagesPath : CKEDITOR.getUrl(CKEDITOR.basePath.substr(0, CKEDITOR.basePath.indexOf("ckeditor/"))+"../editor/ckextraplugins/"+"templates/images/uva/"),

	// The templates definitions.
	templates :
		[
			{
				title: 'Activities Grid',
				image: 'ActivitiesGrid.gif',
				description: 'Grid-based Course Activities',
				html:
'<table border="1" cellpadding="8" style="width: 100%;">' +
'	<tbody>' +
'		<tr>' +
'			<td colspan="3">' +
'				<h3 style="text-align: center;">' +
'					Schedule of Topics &amp; Activities</h3>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<th width="10%">' +
'				Units</th>' +
'			<th width="60%">' +
'				Topics</th>' +
'			<th width="30%">' +
'				Activities</th>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table border="0" cellpadding="3" cellspacing="1" style="width: 100%;">' +
'					<tbody>' +
'						<tr>' +
'							<th width="25%" style="text-align: right;">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">&nbsp;' +
'								</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">&nbsp;' +
'								</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="100%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				<div style="text-align: center;">' +
'					[#]</div>' +
'			</td>' +
'			<td>&nbsp;' +
'				</td>' +
'			<td>' +
'				<table width="99%" border="0" cellpadding="3" cellspacing="1">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>&nbsp;' +
'								</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'	</tbody>' +
'</table>' +
'<p>&nbsp;' +
'	</p>'
			},
			{
				title: 'Activities Menu',
				image: 'ActivitiesMenu.gif',
				description: 'Menu-based Course Activities',
				html:
'<table border="1" cellpadding="8" style="width: 100%;">' +
'	<tbody>' +
'		<tr>' +
'			<th width="60%">' +
'				Topics</th>' +
'			<th width="30%">' +
'				Activities</th>' +
'		</tr>' +
'		<tr>' +
'			<td>' +
'				&nbsp;</td>' +
'			<td>' +
'				<table border="0" cellpadding="3" cellspacing="1" style="width: 100%;">' +
'					<tbody>' +
'						<tr>' +
'							<th style="text-align: right;" width="25%">' +
'								Reading:</td>' +
'							<td width="75%">' +
'								&nbsp;</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Discussion:</td>' +
'							<td>' +
'								&nbsp;</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assignment:</td>' +
'							<td>' +
'								&nbsp;</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Assessment:</td>' +
'							<td>' +
'								&nbsp;</td>' +
'						</tr>' +
'						<tr>' +
'							<th style="text-align: right;">' +
'								Other:</td>' +
'							<td>' +
'								&nbsp;</td>' +
'						</tr>' +
'					</tbody>' +
'				</table>' +
'			</td>' +
'		</tr>' +
'		<tr>' +
'			<br />' +
'		</tr>' +
'		<tr>' +
'		</tr>' +
'	</tbody>' +
'</table>' +
'<p>' +
'	&nbsp;</p>'
			},
			{
				title: 'Home',
				image: 'Home.gif',
				description: 'Home Page Information',
				html:
'<div style="margin-bottom: 0pt">' + 
'	<table border="0" cellpadding="10" cellspacing="1" style="width: 100%">' + 
'		<tbody>' + 
'			<tr>' + 
'				<td style="text-align: center">&nbsp;</td>' + 
'				<td style="width: 100%">&nbsp;</td>' + 
'			</tr>' + 
'			<tr>' + 
'				<th style="vertical-align: top; text-align: right">' + 
'					<span style="font-size: 14px"><span style="color: rgb(0,0,128)"><strong>School/Dept.: </strong></span></span></td>' + 
'				<td style="width: 100%">&nbsp;</td>' + 
'			</tr>' + 
'			<tr>' + 
'				<th style="text-align: right">' + 
'					<span style="font-size: 14px"><span style="color: rgb(0,0,128)"><strong>Course: </strong></span></span></td>' + 
'				<td>&nbsp;</td>' + 
'			</tr>' + 
'			<tr>' + 
'				<th style="text-align: right">' + 
'					<span style="font-size: 14px"><span style="color: rgb(0,0,128)"><strong>Semester: </strong></span></span></td>' + 
'				<td>&nbsp;</td>' + 
'			</tr>' + 
'			<tr>' + 
'				<th style="text-align: right">' + 
'					<span style="font-size: 14px"><span style="color: rgb(0,0,128)"><strong>Instructor(s): </strong></span></span></td>' + 
'				<td>&nbsp;</td>' + 
'			</tr>' + 
'			<tr>' + 
'				<td colspan="2" style="vertical-align: top; text-align: center">' + 
'					<p style="text-align: center">&nbsp;' + 
'						</p>' + 
'				</td>' + 
'			</tr>' + 
'		</tbody>' + 
'	</table>' + 
'</div>'
			}
		]
});

