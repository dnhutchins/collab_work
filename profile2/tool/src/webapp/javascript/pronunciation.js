/*
 * Copyright (c) 2008-2012 The Sakai Foundation
 *
 * Licensed under the Educational Community License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *             http://www.osedu.org/licenses/ECL-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

const pronounsSelect = document.getElementById("pronouns-select");

pronounsSelect && pronounsSelect.addEventListener("change", function (e) {
  showHidePronounsInput();
});

$(document).ready(showHidePronounsInput);

function showHidePronounsInput() {
  if(pronounsSelect) {
    const text = pronounsSelect.options[pronounsSelect.selectedIndex].text;
    var pronounsInput = document.getElementById("pronouns-input");
    var pronounsInputContainer = document.getElementById("pronounsInputContainer");
    if (text === pronounsSelect.dataset.entermyown) {
      pronounsInputContainer && (pronounsInputContainer.style.display = "table-row");
    } else {
      pronounsInputContainer && (pronounsInputContainer.style.display = "none");
      pronounsInput && (pronounsInput.value = "");
    }
  }
}
