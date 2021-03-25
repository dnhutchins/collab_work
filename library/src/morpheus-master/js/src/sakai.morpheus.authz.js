(function ($) {

  $(function () {

    // When the checkboxes change update the cell.
    $('.permissions-table input:checkbox').change(function () {
      $(this).parents('td').toggleClass('active', this.checked);
    }).change();
    $(".permissions-table tr:even").addClass("evenrow");
    // Save the default selected
    $('.permissions-table :checked').parents('td').addClass('defaultSelected');

    $('.permissions-table .permissionDescription').hover(function (e) {
      $(this).parents('tr').children('td').toggleClass('rowHover', e.type === "mouseenter");
    });

    $('.permissions-table th').hover(function (event) {

      var col = ($(this).prevAll().size());
      $('.' + col).add(this).toggleClass('rowHover', event.type === "mouseenter");
    });

    $('.permissions-table th#permission').hover(function (event) {
      $('.permissions-table td.checkboxCell').toggleClass('rowHover', event.type === "mouseenter");
    });

    $('.permissions-table th#permission a').click(function (e) {

      $('.permissions-table .checkGrid input').prop('checked', ($('.checkGrid :checked').length === 0)).change();
      e.preventDefault();
    });
    $('.permissions-table .permissionDescription a').click(function (e) {

        var anyChecked = $(this).parents('tr').find('input:checked').not('[disabled]').length > 0;
        $(this).parents('tr').find('input:checkbox').not('[disabled]').prop('checked', !anyChecked).change();
        e.preventDefault();
    });
    $('.permissions-table th.role a').click(function (e) {

        var col = ($(this).parent('th').prevAll().size());
        var anyChecked = $('.permissions-table .' + col + ' input:checked').not('[disabled]').length > 0;
        $('.permissions-table .' + col + ' input').not('[disabled]').prop('checked', !anyChecked).change();
        e.preventDefault();
    });

    $('#clearall').click(function (e) {

        $(".permissions-table input").not('[disabled]').prop("checked", false).change();
        e.preventDefault();
    });

    if ($(".instruction").text().indexOf("Set permissions for resources in worksite") > -1) {
        $("div.Mrphs-sakai-resources>div.portletBody>h3").before('<div class="alert alert-warning" id="call-results"><span rsf:id="msg=warning"><strong>Warning:</strong> Removing the <em>Read resources</em> permission for any role below blocks their access to <em>all</em> file attachments in any tool in the site, including files attached to site emails. In addition, anyone without this permission is unable to upload files to Assignments or Tests & Quizzes.</span></div>');
    }
  
  });
}) ($PBJQ);
