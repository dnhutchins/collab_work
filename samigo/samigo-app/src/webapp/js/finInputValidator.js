var validateFinInput = function(input) {
  if (!input.value) {
    //Empty inputs are accepted.
    return true;
  }
  //Replace the comma decimal separator as point, the JSF validator does the same and all the JS libraries work with point as decimal separator.
  var rawInput = input.value.replace(/,/g, '.');
  //Replace all the whitespaces.
  rawInput = rawInput.replace(/\s/g,'');
  input.value = rawInput;
  var isValidFinInput = true;
  var numericInputValue = rawInput;
  var complexInputValue = [];
  rawInput.replace(/\{(.+?)\}/g, function(_, m) {complexInputValue.push(m)} );
  // Check if the number is complex first
  if (complexInputValue != '') {
    try{
      //Parsing relies on MathJS https://mathjs.org
      const complexNumber = math.complex(complexInputValue);
    } catch(error) {
      console.debug('The inserted complex number is not valid, please review the syntax. eg: {8.5 + 9.4i}');
      isValidFinInput = false;
    }
  } else {
    // If not complex, lets check if is numeric.
    try {
      //Simple as that, try to add 0.0 to a numeric value.
      const numericNumber = math.add(numericInputValue, 0.0); 
    } catch(error) {
      console.debug('The inserted value is not numeric, please review the syntax. eg: 1.5 , 9, -4, -3.1415');
      isValidFinInput = false;
    }
  }

  // Super hacky way to get the ID of the error div that appears above the questions (needed due to the way jsp auto-creates IDs).
  var lookupString = 'deliverFillInNumeric';
  var errorId = input.id.split(lookupString, 1) + lookupString + ':div_invalid_answer_error';

  if (!isValidFinInput) {
    input.value = '';
    if(errorId != null) {
      // Add the class to show the dashed red border
      $(input).addClass('fin_invalid_error_input');
      // Show the error message above the inputs
      $("[id='" + errorId + "']").show();
      // Show the sr-only label, which will let a screen reader know there is an issue when they tab into the input
      $("[id='" + input.id + "_invalid_error_here']").show();
      // Show the error message at the bottom of the screen next to the Next/Save/Submit buttons
      $("#fin-invalid-answer").show();
    }
    return false;
  } else {
    if(errorId != null) {
      $(input).removeClass('fin_invalid_error_input');
      // We want to check for questions with multiple FIN inputs for a single question, then check
      // if all those inputs are valid, that way we won't hide the invalid error that appears above
      // the question if other inputs are still invalid.
      var parentDiv = $(input).parent();
      var invalidFinInputs = parentDiv.find("input[id$=':fin'].fin_invalid_error_input");
      if(invalidFinInputs.length === 0) {
        $("[id='" + errorId + "']").hide();
      }
      $("[id='" + input.id + "_invalid_error_here']").hide();
      if($('.fin_invalid_error_input').length === 0) {
        $("#fin-invalid-answer").hide();
      }
    }
    return true;
  }
}

function throttle(f, delay) {
  var timer = null;
  return function() {
   var context = this, args = arguments;
   clearTimeout(timer);
   timer = window.setTimeout(function() {
     f.apply(context, args);
   }, delay || 200);
  };
}
