var checkflag = "false";

function checkAll(field) {
if (field != null) {
  if (field.length >0){
// for more than one checkbox
    if (checkflag == "false") {
       for (i = 0; i < field.length; i++) {
           field[i].checked = true;}
       checkflag = "true";
       return "Uncheck all"; }
    else {
       for (i = 0; i < field.length; i++) {
           field[i].checked = false; }
       checkflag = "false";
       return "Check all"; }
  }
  else {
// for only one checkbox
    if (checkflag == "false") {
  field.checked = true;
  checkflag = "true";
  return "Uncheck all"; }
else {
  field.checked = false; 
  checkflag = "false";
  return "Check all"; }

   }
}
}


function uncheck(field){
      field.checked = false; 
  checkflag = "false";
    return "uncheck"; 
}



// this is for multiple choice authoring. uncheck all other radio buttons when one is checked, to make it  behave like they are in an array.

function uncheckOthers(field){
 var fieldname = field.getAttribute("name");
 var tables= document.getElementsByTagName("TABLE");
 var prevCorrectBtn=null;

 for (var i = 0; i < tables.length; i++) {
    if ( tables[i].id.indexOf("mcradiobtn") >=0){
       var radiobtn = tables[i].getElementsByTagName("INPUT")[0];
       if (fieldname!=radiobtn.getAttribute("name")){
          if (radiobtn.checked){
             prevCorrectBtn=radiobtn.getAttribute("name");
          }
          radiobtn.checked = false;
       }
    }
 }
 
var selectId =  field.getAttribute("value");
var inputhidden = document.getElementById("itemForm:selectedRadioBtn");
inputhidden.setAttribute("value", selectId);
switchPartialCredit(fieldname,prevCorrectBtn); 
}

function updateHiddenMultipleChoice() {
  var checkboxes = jQuery("input[id*=':mccheckboxes:']:checked");
  var selectedCheckboxes = "";
  for (var i=0; i <= checkboxes.size()-1; i++) {
    selectedCheckboxes += $(checkboxes[i]).val() + ",";
  }
  selectedCheckboxes = selectedCheckboxes.substring(0, selectedCheckboxes.length-1);
  jQuery('#itemForm\\:selectedCheckboxesAnswers').val(selectedCheckboxes);
}

function switchPartialCredit(newCorrect,oldCorrect){
   var pInput = document.getElementById('itemForm:mcchoices:0:partialCredit');
   if(typeof(pInput) == 'undefined' || pInput == null){
      // partial credit function is disabled
      return;
   }	
   
   var toggleDiv=document.getElementById('partialCredit_toggle');
   if( typeof(toggleDiv) == 'undefined' ||toggleDiv == null){
      return;
   }
   else{
       //setting old one to zero
       if(oldCorrect!=null && oldCorrect!='undefined'){
             var position= oldCorrect.split(":");
             var  prevcorrId="itemForm:mcchoices:"+position[2]+":partialCredit";
             var pInput= document.getElementById(prevcorrId);
             pInput.value=0;
             pInput.style.borderStyle = "solid double";
             pInput.style.borderColor="red";
			 pInput.disabled=false;
             pInput.focus();
             var reminderTextId="itemForm:mcchoices:"+position[2]+":partialCreditReminder";
             var reminderTexElement= document.getElementById(reminderTextId);
             reminderTexElement.style.visibility="visible";
         }
         //setting new one to 100 
         position= newCorrect.split(":");
         var currCorrId="itemForm:mcchoices:"+position[2]+":partialCredit";
         var correctPInput= document.getElementById(currCorrId);
         correctPInput.value=100;
		 correctPInput.disabled=true;
  }
}

function resetInsertAnswerSelectMenus(){
  var selectlist = document.getElementsByTagName("SELECT");

  for (var i = 0; i < selectlist.length; i++) {
        if ( selectlist[i].id.indexOf("insertAdditionalAnswerSelectMenu") >=0){
          selectlist[i].value = 0;
        }
  }

  var toggleDiv=document.getElementById('partialCredit_toggle');
  if( typeof(toggleDiv) == 'undefined' || toggleDiv == null){ return;}
  else{
    var QtypeTable=document.getElementById('itemForm:chooseAnswerTypeForMC');
    QtypeTable.rows[0].cells[0].appendChild(toggleDiv); 
  }
}

function disablePartialCreditField(){
 var pInput = document.getElementById('itemForm:mcchoices:0:partialCredit');
 if(typeof(pInput) == 'undefined' || pInput == null){
    // partial credit function is disabled
    return;
 }
 
 var inputs= document.getElementsByTagName("INPUT");

 for (var i = 0; i < inputs.length; i++) {
    if (inputs[i].name.indexOf("mcradiobtn") >= 0){
	   var radiobtn = inputs[i];
       if (radiobtn.checked){
          var subElement= radiobtn.name.split(":");
          var currCorrId="itemForm:mcchoices:"+subElement[2]+":partialCredit";
		  var correctPInput= document.getElementById(currCorrId);
		  correctPInput.value=100;
          correctPInput.disabled=true;
       }   
    }
 }
}

function clickAddChoiceLink(){
  $('#itemForm\\:hiddenAddChoicelink')[0].click();
}

function clickAddEmiAnswerOptionsLink(){
	var newindex = 0;
	for (i=0; i<document.links.length; i++) {
	  if ( document.links[i].id.indexOf("hiddenAddEmiAnswerOptionsActionlink") >=0){
	    newindex = i;
	    break;
	  }
	}
	document.links[newindex].onclick();
}

function clickAddEmiQuestionAnswerCombinationsLink(){
	var newindex = 0;
	for (i=0; i<document.links.length; i++) {
	  if ( document.links[i].id.indexOf("hiddenAddEmiQuestionAnswerCombinationsActionlink") >=0){
	    newindex = i;
	    break;
	  }
	}
	document.links[newindex].onclick();
}

function countNum(){
  var spanList= document.getElementsByTagName("SPAN");
  var count=1;
  for (var i = 0; i < spanList.length; i++) 
    {
        if(spanList[i].id.indexOf("num")>=0)
         {
           spanList[i].innerHTML = count;
           count++;
         }
    }
  
}

/*
 * document.htmlareas will be undefined if the wysiwyg is anything
 * other then htmlarea, so we know if the onsubmit trick is needed
 * to get htmlarea to work right or not
 *
 */
function editorCheck(){
   if (document.htmlareas==undefined) {
      return true;
   }
   else {
      return false;
   }
}

//display a prompt if the user tries to save the question but has not edited 
//any formulas or variables.  Called on document.ready() for Calculated questions
function initCalcQuestion() {
 var dirty = false;
 $(".changeWatch").change(function() {
         dirty = true;
 });
 $(".saveButton").click(function() {
     if (!dirty) {
         if (!confirm("You have not changed variables or formulas.  Are you sure that you want to Save?")) {
             return false;
         }
     }           
 });
}

$( document ).ready( function() {

    // Add aria-describedby manually as our current JSF version doesn't support this
    // nicely (should look into incorporating passthrough attributes at some point).
    $( "#itemForm\\:minPoints\\:answerminptr").attr("aria-describedby", "answerminptr_info");
    $( "#itemForm\\:answerdsc" ).attr("aria-describedby", "answerdsc_info");
    $( "#assessmentSettingsAction\\:retractDate" ).attr("aria-describedby", "assessmentSettingsAction:lateHandlingDeadlineLabel");
    $( "#assessmentSettingsAction\\:newEntry-retract_date" ).attr("aria-describedby", "assessmentSettingsAction:newEntry-late_handling_deadline_label");

    // validation for points
    $( "#itemForm\\:answerptr" ).change( function() {
        var pointValue = parseFloat( $( this ).val() );
        var negField = $( "#itemForm\\:answerdsc" );
        var minField = $( "#itemForm\\:minPoints\\:answerminptr" );
        // do not allow negative points for point value
        if (pointValue < 0) {
            validationWarningSetDefault($( this ), "0");
            validationWarningSetDefault(negField, "0");
            validationWarningSetDefault(minField, "");
        } else {
            // negValue should be less than pointValue
            var negValue = parseFloat(negField.val());
            if (negValue < 0 || negValue > pointValue) {
                validationWarningSetDefault(negField, "0");
            }
            // minField may not be on the page if disabled
            if (minField) {
                var minValue = parseFloat(minField.val());
                if (minValue < 0 || minValue > pointValue) {
                    validationWarningSetDefault(minField, "");
                }
            }
        }
    });

    // validation for minPoints
    $( "#itemForm\\:minPoints\\:answerminptr" ).change( function() {
      var pointValue = parseFloat( $( "#itemForm\\:answerptr" ).val() );
      var minValue = parseFloat( $( this ).val() );
      if(minValue == null || minValue == "" || minValue == 0) {
        // If minPoints have been removed, re-enable negative points
        $("#itemForm\\:answerdsc").removeProp('disabled');
        $("#answerdsc_warning").hide();
      } else {
        // minValue should not be greater than pointValue
        if (minValue < 0 || minValue > pointValue) {
          validationWarningSetDefault($( this ), "0")
        } else {
          // minValue is valid disable negative points
          var negField = $("#itemForm\\:answerdsc");
          if (negField) {
            negField.prop('disabled', true);
            negField.val("");
            $("#answerdsc_warning").show();
          }
        }
      }
    });

    // validation for negative points, only on multiple choice and true/false questions
    $( "#itemForm\\:answerdsc" ).change( function() {
      var pointValue = parseFloat( $("#itemForm\\:answerptr").val() );
      var negValue = parseFloat ( $( this ).val() );
      if(negValue == null || negValue == "" || negValue == 0) {
        // If negValue has been removed, re-enable min points
        $("#itemForm\\:minPoints\\:answerminptr").removeProp('disabled');
        $("#answerminptr_warning").hide();
      } else {
        // minValue should not be equal to or greater than pointValue
        if (negValue < 0 || negValue > pointValue) {
          validationWarningSetDefault($( this ), "0")
        } else {
          // negValue should be disabled if using minPoints
          var minField = $("#itemForm\\:minPoints\\:answerminptr");
          if (minField) {
            minField.prop('disabled', true);
            minField.val("");
            $("#answerminptr_warning").show();
          }
        }
      }
    });

    $( function() {
      if (document.querySelector("input[name='itemForm:partialCredit_NegativeMarking']:checked")) {
        // This is the partial credit option
        let minField = document.getElementById("itemForm:minPoints:answerminptr");
        minField.value = "";
      }
    });

    // Fix the input value and display for the correct answer in Multiple Choice when entering with partial credit enabled.
    $('[id$="mcradiobtn"]').click( function(e) {

        // Transform the previous full credit label into an empty text field
        $('[id$="partialCredit"]').removeAttr('disabled');
        $('[id$="partialCredit"]').attr('type', 'text');
        $('#correctAnswerPC').remove();

        // For the choice that was marked as correct, replace the editable point value field with a static value/label of 100%
        pcBox = $('#'+this.id.replace(/:/g, '\\:').replace('mcradiobtn', 'partialCredit'));
        pcBox.after('<span id="correctAnswerPC">100%</span>');
        pcBox.attr('disabled', true);
        pcBox.attr('type', 'hidden');
        pcBox.val("0");
    });

    // Apply the above when the form loads.
    $('[id$="mcradiobtn"]').each(function() {
        if( $("input", this).attr("checked") ) {
            $("input", this).click();
        }
    });

    // Setup extended time radios
    var userRadioButton = $('#assessmentSettingsAction\\:extendedEnableUser');
    var userValueDropdown = $('#assessmentSettingsAction\\:newEntry-user');
    var groupRadioButton = $('#assessmentSettingsAction\\:extendedEnableGroup');
    var groupValueDropdown = $('#assessmentSettingsAction\\:newEntry-group');
    groupRadioButton.attr("aria-describedby", "extendedTimeMultipleGroupWarning");
    $('#assessmentSettingsAction\\:extendedTimeAdd').attr("aria-describedby", "extendedTimeUserGroupInfo");
    $('#assessmentSettingsAction\\:extendedTimeUpdate').attr("aria-describedby", "extendedTimeUserGroupInfo");
    $('input[name="assessmentSettingsAction\\:userOrGroup"]').change(function () {
        var $t = $(this);
        var $thisSelect;
        var $otherSelect;

        if($t.attr('id') === 'assessmentSettingsAction:extendedEnableUser') {
            $thisSelect = userValueDropdown;
            $otherSelect = groupValueDropdown;
            $('#extendedTimeMultipleGroupWarning').hide();
        } else {
            $thisSelect = groupValueDropdown;
            $otherSelect = userValueDropdown;
            $('#extendedTimeMultipleGroupWarning').show();
        }

        $thisSelect.removeProp('disabled')
        $otherSelect.prop('disabled', 'disabled');
        $otherSelect.val('');
    });

    if(userValueDropdown.val() === '') {
      userValueDropdown.prop('disabled', 'disabled');
      userRadioButton.prop('checked', false);
    } else {
      userRadioButton.prop('checked', true);
    }

    if(groupValueDropdown.val() === '') {
      groupValueDropdown.prop('disabled', 'disabled');
      groupRadioButton.prop('checked', false);
    } else {
      groupRadioButton.prop('checked', true);
      $('#extendedTimeMultipleGroupWarning').show();
    }

    // If no radio button has been set, then select the user radio button so we have a default
    if(!userRadioButton.prop('checked') && !groupRadioButton.prop('checked')) {
      userRadioButton.prop('checked', true);
      userValueDropdown.removeProp('disabled');
    }
});

function validationWarningSetDefault(element, value) {
    $( element ).animate({ backgroundColor: "red" });
    $( element ).val(value);
    $( element ).animate({ backgroundColor: "transparent" });
}

/**
 * adds a change handler to the pulldown menu, which shows/hides the rich text editor
 * for the match part of the MatchItemBean.  Odd syntax for id required to find the
 * jsf pulldown menu, standard #<pulldown> would not retrieve the component.
 * @param pulldown
 * @param feedbackContainerID the ID of the feedback container to conditionally show/hide based on the pulldown selection
 * @param noneOfTheAboveFeedbackMsgID the ID of the container which contains the feedback not available message for none of the above selection
 * @param existingFeedbackMsgID the ID of the container which contains the feedback not available message for existing selection
 */
function applyMenuListener(pulldown, feedbackContainerID, noneOfTheAboveFeedbackMsgID, existingFeedbackMsgID) {
	var $pulldownHolder = $("[id='itemForm:" + pulldown + "']");
	$pulldownHolder.change( function() {
		var applyNoFeedbackChanges = (feedbackContainerID !== undefined && feedbackContainerID !== null) && (noneOfTheAboveFeedbackMsgID !== undefined && noneOfTheAboveFeedbackMsgID !== null);
		var $feedbackContainer = applyNoFeedbackChanges ? $("[id='itemForm:" + feedbackContainerID + "']") : null;
		var $noneOfTheAboveFeedbackMsgID = applyNoFeedbackChanges ? $("[id='itemForm:" + noneOfTheAboveFeedbackMsgID + "']") : null;
		var $existingFeedbackMsgID = applyNoFeedbackChanges ? $("[id='itemForm:" + existingFeedbackMsgID + "']") : null;
		var $editor = $(this).parent("div").find("div.toggle_link_container").parent("td:last");
		if (this.value === "*new*") {
			$editor.show();
			if (applyNoFeedbackChanges) {
				$feedbackContainer.show();
				$noneOfTheAboveFeedbackMsgID.hide();
				$existingFeedbackMsgID.hide();
			}
		} else if (this.value === "*None of the Above*") {
			$editor.show();
			if (applyNoFeedbackChanges) {
				$feedbackContainer.hide();
				$noneOfTheAboveFeedbackMsgID.show();
				$existingFeedbackMsgID.hide();
			}
		} else {
			$editor.hide();
			if (applyNoFeedbackChanges) {
				$feedbackContainer.hide();
				$noneOfTheAboveFeedbackMsgID.hide();
				$existingFeedbackMsgID.show();
			}
		}
	});
	
	// hide the match if needed
	$pulldownHolder.change();
}

//consolidate common used functions here for assessment settings
//improve feedback UI, get rid of page reload bugid:5574 -Qu 10/31/2013

// If we select "No Feedback will be displayed to the student"
// it will disable and uncheck feedback as well as blank out text, otherwise,	
// if a different radio button is selected, we reenable feedback checkboxes & text.
function disableAllFeedbackCheck(feedbackType)
{
    var noFeedback = 3;

    if (feedbackType == noFeedback){
     	$("#assessmentSettingsAction\\:feedbackComponentOption input").prop("disabled", true);
		$(".respChoice input").prop({disabled:true, checked:false});
	}
    else
	{
    	$("#assessmentSettingsAction\\:feedbackComponentOption input").prop("disabled", false);
    	if ($("input[name=assessmentSettingsAction\\:feedbackComponentOption]:checked").val() == 1) {
    		$(".respChoice input").prop({disabled:true, checked:false});
    	} else {
    		$(".respChoice input").prop("disabled", false);
    	}
	}
    disableFeedbackDateCheck(feedbackType);
}

// Display the date selectors when the feedback is shown by date.
function disableFeedbackDateCheck(feedbackType) {
	var dateFeedback = 2;

    if (feedbackType == dateFeedback) {
        $("#feedbackByDatePanel").show();
        $("input#assessmentSettingsAction\\:feedbackDate.hasDatepicker").prop("disabled", false);
        $("input#assessmentSettingsAction\\:feedbackEndDate.hasDatepicker").prop("disabled", false);
        $("td.feedbackColumn1 > img.ui-datepicker-trigger").prop("hidden", false);
        $("td.feedbackColumn2").prop("hidden", false);
    } else {
        $("#feedbackByDatePanel").hide();
        $("input#assessmentSettingsAction\\:feedbackDate.hasDatepicker").prop("disabled", true);
        $("input#assessmentSettingsAction\\:feedbackDate.hasDatepicker").val( "" );
        $("input#assessmentSettingsAction\\:feedbackEndDate.hasDatepicker").prop("disabled", true);
        $("input#assessmentSettingsAction\\:feedbackEndDate.hasDatepicker").val( "" );
        $("td.feedbackColumn1 > img.ui-datepicker-trigger").prop("hidden", true);
        $("td.feedbackColumn2").prop("hidden", true);
    }
}

function disableAllFeedbackCheckTemplate(feedbackType)
{
	// By convention we start all feedback JSF ids with "feedback".
	var feedbackIdFlag = "templateEditorForm:feedbackComponent";
	var noFeedback = "3";
	var feedbacks = document.getElementsByTagName('INPUT');

	for (i=0; i<feedbacks.length; i++)
	{
		if (feedbacks[i].name.indexOf(feedbackIdFlag)==0)
		{
			if (feedbackType == noFeedback)
			{
				if (feedbacks[i].type == 'checkbox')
				{
					feedbacks[i].checked = false;
					feedbacks[i].disabled = true;
				}
				else if (feedbacks[i].type == 'text')
				{
					feedbacks[i].value = "";
					feedbacks[i].disabled = true;
				}
				else if ((feedbacks[i].type == 'radio') && (feedbacks[i].name.indexOf(feedbackComponentOptionFlag)==0))
				{
					if(feedbacks[i].value == 2) {
						feedbacks[i].checked = true;
					}
					if(feedbacks[i].value == 1) {
						feedbacks[i].checked = false;
						feedbacks[i].disabled = true;
					}
				}
			}
			else
			{
				feedbacks[i].disabled = false;
			}
		}
	}
}

$(window).load( function() {
	checkNoFeedbackOnLoad();
});

function checkNoFeedbackOnLoad(){
	var noFeedback = 3;
	var feedbackByDate = 2;
	var feedbackType = $("input[name=assessmentSettingsAction\\:feedbackDelivery]:checked").val();

	if(feedbackType == noFeedback) {
		$("#assessmentSettingsAction\\:feedbackComponentOption input").prop("disabled", true);
		$(".respChoice input").prop('disabled', true);
	}
	if(feedbackType == feedbackByDate) {
		$("#feedbackByDatePanel").show();
	}
	disableFeedbackDateCheck(feedbackType);
}

function disableOtherFeedbackComponentOption(field)
{
	var fieldValue = field.getAttribute("value");
	if(fieldValue ==1 )
		$(".respChoice input").prop({disabled:true, checked:false});
	else
		$(".respChoice input").prop("disabled", false);
}

function validateUrl(){
  var list =document.getElementsByTagName("input");
  for (var i=0; i<list.length; i++){
    if (list[i].id.indexOf("finalPageUrl") >=0){
      var finalPageUrl = list[i].value;
	  if (finalPageUrl.substring(0,4).toLowerCase().indexOf("http") == -1)
	  {
		finalPageUrl = "http://" + finalPageUrl;
	  }
	  //alert(finalPageUrl);
      window.open(finalPageUrl,'validateUrl');
    }
  }
}

function updateItemNavigation(isFromItemNavigation)
{
  var inputhidden = document.getElementById("assessmentSettingsAction:itemNavigationUpdated");
  inputhidden.value = isFromItemNavigation;
}
    
function uncheckOther(field){
 var fieldname = field.getAttribute("name");
 var inputList = document.getElementsByTagName("INPUT");

 for(i = 0; i < inputList.length; i++){
    if((inputList[i].name.indexOf("background")>=0)&&(inputList[i].name != fieldname))
         inputList[i].checked=false;
      
 }
}

function showHideReleaseGroups(){
  var showGroups;
  var el = document.getElementById("assessmentSettingsAction:releaseTo");
  if (el != null && el.selectedIndex == 2) {
	document.getElementById("groupDiv").style.display = "block";
	document.getElementById("groupDiv").style.width = "80%";
  }
  else {
	document.getElementById("groupDiv").style.display = "none";
  }
}

function setBlockDivs()
{  
   //alert("setBlockDivs()");
   var divisionNo = ""; 
   var blockDivs = ""; 
   blockElements = document.getElementsByTagName("div");
   //alert("blockElements.length" + blockElements.length);
   for (i=0 ; i < blockElements.length; i++)
   {
      divisionNo = "" + blockElements[i].id;
	  //alert("divisionNo=" + divisionNo);
	  //alert("display=" + blockElements[i].style.display);
      if(divisionNo.indexOf("__hide_division_assessmentSettingsAction") >=0 && blockElements[i].style.display == "block")
      { 
         //alert("divisionNo=" + divisionNo);
         var id = divisionNo.substring(41);
		 if (blockDivs == "") {
            blockDivs = id;
         }
		 else {
			 blockDivs = blockDivs + ";" + id; 
		 }
		 //alert("blockDivs=" + blockDivs);
	  }
   }
   //document.forms[0].elements['assessmentSettingsAction:blockDivs'].value = "_id224";
   document.forms[0].elements['assessmentSettingsAction:blockDivs'].value = blockDivs;
}

function showExtendedTimeOptions() {
  var options = $('div[id$="extendedTimeOptions"]');
  if (options.is(":hidden")) {
    options.show();
    options.removeProp('disabled');

    // Grab the settings from assessments for exceptions, this is so we can grab
    // any assessment settings that were updated/changed but not saved yet.
    var assessmentStartDate = $('input[id$="startDate"]');
    var assessmentStartDateHidden = $('input[id="startDateISO8601"]');
    var assessmentEndDate = $('input[id$="endDate"]');
    var assessmentEndDateHidden = $('input[id="endDateISO8601"]');
    var assessmentTimedAssessment = $('input[id$="selTimeAssess"]');
    var assessmentTimedMinutes = $('select[id$="timedMinutes"]');
    var assessmentTimedHours = $('select[id$="timedHours"]');
    var assessmentLateHandlingNo = $('input[id$="lateHandling:0"]');
    var assessmentLateHandlingYes = $('input[id$="lateHandling:1"]');
    var assessmentRetractDate = $('input[id$="retractDate"]');
    var assessmentRetractDateHidden = $('input[id="retractDateISO8601"]');
    $('input[id$="newEntry-start_date"]').val(assessmentStartDate.val());
    $('input[id="newEntry-start_date-iso8601"]').val(assessmentStartDateHidden.val());
    $('input[id$="newEntry-due_date"]').val(assessmentEndDate.val());
    $('input[id="newEntry-due_date-iso8601"]').val(assessmentEndDateHidden.val());
    $('input[id$="selTimeAssessException"]').prop('checked', assessmentTimedAssessment.prop('checked'));
    $('select[id$="newEntry-mins"]').val(assessmentTimedMinutes.val());
    $('select[id$="newEntry-hours"]').val(assessmentTimedHours.val());
    $('input[id$="newEntry-late_handling:0"]').prop('checked', assessmentLateHandlingNo.prop('checked'));
    $('input[id$="newEntry-late_handling:1"]').prop('checked', assessmentLateHandlingYes.prop('checked'));
    $('input[id$="newEntry-retract_date"]').val(assessmentRetractDate.val());
    $('input[id="newEntry-retract_date-iso8601"]').val(assessmentRetractDateHidden.val());
    checkUncheckTimeBox('selTimeAssessException', 'newEntry-hours', 'newEntry-mins');
    checkLastHandling('newEntry-late_handling', 'newEntry-late_handling_deadline_label', 'newEntry-retract_date');
  }
}

function clearExtendedTime() {
  var options = $('div[id$="extendedTimeOptions"]');
  options.hide();
  options.prop('disabled', true);
  var userRadioButton = $('#assessmentSettingsAction\\:extendedEnableUser');
  var userValueDropdown = $('#assessmentSettingsAction\\:newEntry-user');
  userValueDropdown.val("");
  // Calling change() will fire the logic in the change event which will disable the group settings
  userRadioButton.prop('checked', true).change();
}

function checkUncheckTimeBox(timedCheckBoxId, timedHourId, timedMinuteId){
  var timedCheckBox = $('input[id$="' + timedCheckBoxId + '"]')[0];
  var timedHours = $('select[id$="' + timedHourId + '"]')[0];
  var timedMinutes = $('select[id$="' + timedMinuteId + '"]')[0];
  if(timedCheckBox !== null)
  {
    if(!timedCheckBox.checked)
    {
      if(timedHours !== null)
      {
        for(i=0; i<timedHours.options.length; i++)
        {
          timedHours.options[i].selected = (i===0);
        }
        timedHours.disabled = true;
      }
      if(timedMinutes !== null)
      {
        for(i=0; i<timedMinutes.options.length; i++)
        {
          timedMinutes.options[i].selected = (i===0);
        }
        timedMinutes.disabled = true;
      }
    }
    else 
    { // SAM-2121: now the "Timed Assessment" box is checked"
      // I wish we didn't have to submit this form now, but I could not get it to work properly without submitting.
      // SAM-2262: fixed
      timedHours.disabled = false;
      timedMinutes.disabled = false;
      //document.forms[0].submit();
    }    
  }
}

function initTimedCheckBox(timedCheckBoxId, timedHourId, timedMinuteId){
  var timedCheckBox = $('input[id$="' + timedCheckBoxId + '"]')[0];
  var timedHours = $('select[id$="' + timedHourId + '"]')[0];
  var timedHoursVal = timedHours.options[timedHours.selectedIndex].value;
  var timedMinutes = $('select[id$="' + timedMinuteId + '"]')[0];
  var timedMinutesVal = timedMinutes.options[timedMinutes.selectedIndex].value;
  if((timedHoursVal !== "0") || (timedMinutesVal !== "0")) {
    timedCheckBox.checked=true;
  }
}

function lockdownAnonyGrading(value) {
	if (value == 'Anonymous Users') {
		$('#assessmentSettingsAction\\:anonymousGrading').prop('checked', 'checked');
		$('#assessmentSettingsAction\\:anonymousGrading').prop('disabled', 'disabled');
	} 
	else {
		$('#assessmentSettingsAction\\:anonymousGrading').prop('checked', '');
		$('#assessmentSettingsAction\\:anonymousGrading').prop('disabled', '');
	}
}

function lockdownGradebook(value) {
	if (value == 'Anonymous Users') {
		$('#assessmentSettingsAction\\:toDefaultGradebook').prop('checked', '');
		$('#assessmentSettingsAction\\:toDefaultGradebook').prop('disabled', 'disabled');
	} 
	else {
		$('#assessmentSettingsAction\\:toDefaultGradebook').prop('disabled', '');
	}
}

function show_multiple_text(show_multiple_link){
	$('.simple_text_area').each(function(){
		var $currentStatus=$(this).siblings('[type="hidden"]');
		if(typeof $currentStatus.data("first") != 'undefined' && typeof $currentStatus.data("second") != 'undefined'){
			show_editor($currentStatus.data("first"),$currentStatus.data("second"));
		}
	});
	$(show_multiple_link).hide();
}

function checkLastHandling(lateHandlingId, lateHandlingDeadlineLabelId, retractDateId) {
  var isDisabled = $('input[id*="' + lateHandlingId + '"]:checked').val();
  var lateHandlingDeadline = $('label[id*="' + lateHandlingDeadlineLabelId + '"]');
  var retractDate = $('input[id*="' + retractDateId + '"]');
  if (isDisabled === "2") {
    $(lateHandlingDeadline).prop("disabled", true);
    $(lateHandlingDeadline).hide();
    $(retractDate).prop("disabled", true);
    // The calendar button gets created dynamically so we use .next() to hide it
    $(retractDate).next().hide();
    $(retractDate).hide();
  } else {
    $(lateHandlingDeadline).show();
    $(lateHandlingDeadline).removeProp('disabled');
    $(retractDate).show();
    $(retractDate).removeProp('disabled');
    // The calendar button gets created dynamically so we use .next() to show it
    $(retractDate).next().show();
  }
}

//if the containing frame is small, then offsetHeight is pretty good for all but ie/xp.
//ie/xp reports clientHeight == offsetHeight, but has a good scrollHeight
function mySetMainFrameHeight(id)
{
	mySetMainFrameHeight(id, null);
}

function mySetMainFrameHeight(id, minHeight)
{
	// run the script only if this window's name matches the id parameter
	// this tells us that the iframe in parent by the name of 'id' is the one who spawned us
	if (typeof window.name != "undefined" && id != window.name) return;

	var frame = parent.document.getElementById(id);
	if (frame)
	{

		var objToResize = (frame.style) ? frame.style : frame;

		var height; 
		
		var scrollH = document.body.scrollHeight;
		var offsetH = document.body.offsetHeight;
		var clientH = document.body.clientHeight;
		var innerDocScrollH = null;

		if (typeof(frame.contentDocument) != 'undefined' || typeof(frame.contentWindow) != 'undefined')
		{
			// very special way to get the height from IE on Windows!
			// note that the above special way of testing for undefined variables is necessary for older browsers
			// (IE 5.5 Mac) to not choke on the undefined variables.
			var innerDoc = (frame.contentDocument) ? frame.contentDocument : frame.contentWindow.document;
			innerDocScrollH = (innerDoc != null) ? innerDoc.body.scrollHeight : null;
		}

		if (document.all && innerDocScrollH != null)
		{
			// IE on Windows only
			height = innerDocScrollH;
		}
		else
		{
			// every other browser!
			height = offsetH;
			if(innerDocScrollH != null && innerDocScrollH > height){
				height = innerDocScrollH;
			}
		}

		// here we fudge to get a little bigger
		//gsilver: changing this from 50 to 10, and adding extra bottom padding to the portletBody		
		var newHeight = height + 150;
		//contributed patch from hedrick@rutgers.edu (for very long documents)
		if (newHeight > 32760)
		newHeight = 32760;

		// no need to be smaller than...
		if(minHeight && minHeight > newHeight){
			newHeight = minHeight;
		}
		objToResize.height=newHeight + "px";
	
		var s = " scrollH: " + scrollH + " offsetH: " + offsetH + " clientH: " + clientH + " innerDocScrollH: " + innerDocScrollH + " Read height: " + height + " Set height to: " + newHeight;

	}
}

function resetSelectMenus(){
  var selectlist = document.getElementsByTagName("SELECT");

  for (var i = 0; i < selectlist.length; i++) {
        if ( selectlist[i].id.indexOf("changeQType") >=0){
          selectlist[i].value = "";
        }
  }
}

function clickInsertLink(field){
  var insertlinkid = field.id.replace("changeQType", "hiddenlink");
  var hiddenSelector = "#" + insertlinkid.replace( /(:|\.|\[|\]|,)/g, "\\$1" );
  $(hiddenSelector)[0].click()
}

// Show MathJax warning messages if applicable
if (typeof MathJax != 'undefined') {
  $(document).ready(function() {
    $(".mathjax-warning").show();
  });
}

function toggleCategories(checkbox) {
    // Toggle categories selector. If categories are disabled it won't exist
    // so check first.
    var categoryDiv = $('#assessmentSettingsAction\\:toGradebookCategory');
    if (categoryDiv.length) {
        if ($(checkbox).prop("checked")) {
            categoryDiv.fadeIn();
        } else {
            categoryDiv.fadeOut();
        }
    }
}

function expandAccordion(iframId){
    $('div#jqueryui-accordion > .ui-accordion-content').show();
    mySetMainFrameHeight(iframId);
    $("#collapseLink").show();
    $("#expandLink").hide();
    $("div#jqueryui-accordion > h3.ui-accordion-header > span").removeClass("ui-icon-triangle-1-e").addClass("ui-icon-triangle-1-s");
    $("div#jqueryui-accordion > h3.ui-accordion-header").addClass("ui-accordion-header-active ui-state-active");
}

function collapseAccordion(iframId){
    $('.ui-accordion-content').hide();
    mySetMainFrameHeight(iframId);
    $("#collapseLink").hide();
    $("#expandLink").show();
    $("div#jqueryui-accordion > h3.ui-accordion-header > span").removeClass("ui-icon-triangle-1-s").addClass("ui-icon-triangle-1-e");
    $("div#jqueryui-accordion > h3.ui-accordion-header").removeClass("ui-accordion-header-active ui-state-active");
}

