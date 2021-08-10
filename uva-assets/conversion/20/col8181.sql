update SAKAI_USER set EMAIL=replace(EMAIL, "@gmail.com", "@example.com"), EMAIL_LC=replace(EMAIL_LC, "@gmail.com", "@example.com") where EMAIL like 'collab.test.mail+%';
update SAKAI_USER set EMAIL=replace(EMAIL, "collab.test.mail+", ""), EMAIL_LC=replace(EMAIL_LC, "collab.test.mail+", "") where EMAIL like 'collab.test.mail+%';
