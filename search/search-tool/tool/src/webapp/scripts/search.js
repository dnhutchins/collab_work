/**********************************************************************************
 * $URL$
 * $Id$
 ***********************************************************************************
 *
 * Copyright (c) 2003, 2004, 2005, 2006 The Sakai Foundation
 *
 * Licensed under the Educational Community License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *       http://www.opensource.org/licenses/ECL-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 **********************************************************************************/

function selectTabs() {
	var work = selectTabs.arguments;
	for ( i = 0; i < work.length-2; i+=3) {
	   
		var el = document.getElementById(work[i]);
		if ( el ) {
		    if ( el.className == work[i+1] ) {
				el.className = work[i+2];
			}
		}
	}
}



/*
 * Handlers for automated loading
 */ 
 _LOADERS = Array();

function callAllLoaders() {
	var i, loaderFunc;
	for(i=0;i<_LOADERS.length;i++) {
		loaderFunc = _LOADERS[i];
		if(loaderFunc != callAllLoaders) loaderFunc();
	}
}

function appendLoader(loaderFunc) {
	if(window.onload && window.onload != callAllLoaders)
		_LOADERS[_LOADERS.length] = window.onload;

	window.onload = callAllLoaders;

	_LOADERS[_LOADERS.length] = loaderFunc;
}

function setMainFrameHeightNoScroll(id, shouldScroll) {
	if (typeof(shouldScroll) == 'undefined') {
		shouldScroll = true;
	}
	// run the script only if this window's name matches the id parameter
	// this tells us that the iframe in parent by the name of 'id' is the one who spawned us
	id = id.replace(/[^a-zA-Z0-9]/g,"x");
	id = "Main" + id;

	if (typeof window.name != "undefined" && id != window.name) return;

	var frame = parent.document.getElementById(id);
	if (frame)
	{
		// reset the scroll
		if (shouldScroll) {
		  parent.window.scrollTo(0,0);
		}

		var objToResize = (frame.style) ? frame.style : frame;
//		alert("After objToResize");

		var height; 
		
		var scrollH = document.body.scrollHeight;
		var offsetH = document.body.offsetHeight;
		var docElOffsetH = document.documentElement.offsetHeight;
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

//		alert("After innerDocScrollH");
	
		if (document.all && innerDocScrollH != null)
		{
			// IE on Windows only
			height = innerDocScrollH;
		}
		else
		{
			// every other browser!
			if (docElOffsetH > offsetH) {
			  height = docElOffsetH;
			} else {
			  height = offsetH;
			}
		}

		// here we fudge to get a little bigger
		//gsilver: changing this from 50 to 10, and adding extra bottom padding to the portletBody		
		var newHeight = height + 10;
		
		// no need to be smaller than...
		//if (height < 200) height = 200;
		objToResize.height=newHeight + "px";
		
		
		var s = " scrollH: " + scrollH + " offsetH: " + offsetH + " clientH: " + clientH + " innerDocScrollH: " + innerDocScrollH + " Read height: " + height + " Set height to: " + newHeight;
//		window.status = s;
//		alert(s);
		//window.location.hash = window.location.hash;
		if (shouldScroll) {
		  var anchor = document.location.hash;
		  if (anchor != null && anchor.length > 0 && anchor.charAt(0) == '#') {
		    anchor = anchor.substring(1);
		    var coords = getAnchorPosition(anchor);
		    var framey = findPosY(frame);
		    parent.window.scrollTo(coords.x, coords.y + framey);
		  }
		}

		if (parent.postIframeResize){ 
			parent. postIframeResize(id);
		}
	}

}

// This invaluable function taken from QuirksMode @ http://www.quirksmode.org/index.html?/js/findpos.html
// Portable to virtually every browser, with a few caveates.
function findPosY(obj) {
  var curtop = 0;
  if (obj.offsetParent) {
    while (obj.offsetParent) {
      curtop += obj.offsetTop
	obj = obj.offsetParent;
    }
  } else if (obj.y) {
    curtop += obj.y;
  }
  return curtop;
}

function getAnchorPosition( anchorName){ 
 if (document.layers) {
    var anchor = document.anchors[anchorName];
    return { x: anchor.x, y: anchor.y };
  }
  else if (document.getElementById) {
    var anchor = document.anchors[anchorName];
    var coords = {x: 0, y: 0 };
    while (anchor) {
      coords.x += anchor.offsetLeft;
      coords.y += anchor.offsetTop;
      anchor = anchor.offsetParent;
    }
    return coords;
  }
}
function installSherlock(name,cat,updateURL,iconURL) {
  if ((typeof window.sidebar == "object") && (typeof
  window.sidebar.addSearchEngine == "function"))
  {
    window.sidebar.addSearchEngine(
    	updateURL,
    	iconURL,
    	name,
		cat); 
  }
	
}

function addSherlockButton(name,cat,updateURL,iconURL)
{
  if ((typeof window.sidebar == "object") && (typeof
  window.sidebar.addSearchEngine == "function"))
  {
    var functionCall="installSherlock('"+name+"','"+cat+"','"+updateURL+"','"+iconURL+"' ); return false; ";
    var tag="<a href=\"#\" id=\"addSherlockButton\" onclick=\""+
    	functionCall+
    	"\" ><img src=\"/library/image/transparent.gif\" "+
    	"border=\"0\"   title=\"Install Browser Search Plugin\" "+
    	" alt=\"Install Browser Search Plugin\" /></a>";
    var sherlockButton=document.getElementById('sherlockButtonHolder');
    if ( sherlockButton) {
    	sherlockButton.innerHTML = tag;
    }
  } 
}

function showTools(result) {
	    $(".showHide"+result).show();
	    $("#showLink"+result).hide();
	    $("#hideLink"+result).show();
}

function hideTools(result) {
	    $(".showHide"+result).hide();
	    $("#showLink"+result).show();
	    $("#hideLink"+result).hide();
}


$(function () {

    var isHidden=false;
    var target = $('<div id="sitesByTerm" />');
    var hideShowBar = $('<span class="searchSpecificHide"></span>');
    var hider = $('<i class="fa fa-caret-up"></i>&nbsp;&nbsp;&nbsp;Hide Site Selection&nbsp;&nbsp;&nbsp;<i class="fa fa-caret-up"></i>');
    var shower = $('<i class="fa fa-caret-down"></i>&nbsp;&nbsp;&nbsp;Show Site Selection&nbsp;&nbsp;&nbsp;<i class="fa fa-caret-down"></i>');
    var inner = $('<div id="searchSpecificInner" />');
    var leftPane = $('<div class="leftPane" />');
    var rightPane = $('<div class="rightPane" />');
    var ResultCount=0;


    inner.append(leftPane);
    inner.append(rightPane);

    hideShowBar.html(hider);  
    target.append(hideShowBar);
    target.append(inner);

    // Setup hide/show for aggregated results with more than 3 tool results
    $(".searchItem").each(function (mydiv){
        var ToolCount=0;
        $(this).append("<a id=\"hideLink"+ResultCount+"\" href=\"javascript:hideTools("+ResultCount+")\">Less...</a>");
        $("#hideLink"+ResultCount).hide();
        $(this.children).each(function (index){
            if (ToolCount>3){
                $(this).hide()
                $(this).addClass("showHide"+ResultCount)
            }
            if (ToolCount == 4){
                $(this).after("<a id=\"showLink"+ResultCount+"\" href=\"javascript:showTools("+ResultCount+")\">More...</a>")
            }
            ToolCount++
        })
    ResultCount++
    })

    // Group sites by term with appropriate checkboxes
    $('.term', '#sitesByTerm').each(function (i, term) {
        var title = $('h2', term);
        var termType = $.trim($('.term-type', term).text());
        var sites = $('.site', term).map(function () {
            return {
                siteid: $(this).find('.site-id').text(),
                title: $(this).find('.site-title').text(),
                description: $(this).find('.site-short-description').text()
            };
        }).toArray();

        var term = $('<div class="term-section" />');

        var title_elt = $('<div class="manage-searchable-entry term-entry" />');
        title_elt.append($('<h3 class="title" />').text(title.text()));
        title_elt.append($('<input type="checkbox" class="term-searchable searchable-checkbox">'));
        term.append(title_elt);

        $.each(sites, function (i, site) {
            var item = $('<div class="manage-searchable-entry site-entry" />');
            item.append($('<i class="fa site-entry-star" />'));

            if ($('#selectedTabLabelValue').text().trim() == '2' && site.description) {
                item.append($('<span class="title" />').text(site.description));
            } else {
                item.append($('<span class="title" />').text(site.title));
            }
        var isSelected = "";
        if(lastSites.split(",").indexOf(site.siteid.trim()) > -1) {
            isSelected = "checked";
        }

            item.append($('<input type="checkbox" class="site-searchable searchable-checkbox" '+isSelected+'>').data("site-id", site.siteid.trim()));

            term.append(item);
        });

        if (termType === "course") {
            leftPane.append(term);
        } else {
            rightPane.append(term);
        }
    });



    var update_term_state = function (term) {
        // If an entire section's sites are checked, check the title too
        var checks = $('.site-searchable', term).map(function () { return $(this).prop('checked') }).toArray();
        var allTermSitesChecked = (checks.indexOf(false) < 0);
        $('.term-searchable', term).prop('checked', allTermSitesChecked);

        // Apply our 'entry-searchable' styles to anything checked
        $('.entry-searchable', term).removeClass('entry-searchable');
        $('.searchable-checkbox:checked', term).closest('.manage-searchable-entry').addClass('entry-searchable');
    }


    // Set the initial state upon load
    $('.term-section', target).each(function (i, term) {
        update_term_state(term);
    });

    // Add the updated display to the DOM
    $('#sitesByTerm').replaceWith(target);


    if ($('#searchSpecific').prop("checked")) {
        $('#searchSpecificInner').hide();
        $('#sitesByTerm').show();
        $('.searchSpecificHide').html(shower);
        isHidden = true;
    } else {
        $('#sitesByTerm').hide();
    }



    $('.term-searchable').on('change', function () {
        var setting = $(this).prop('checked');

        var entry = $(this).closest('.manage-searchable-entry');
        if ($(this).prop('checked')) {
            entry.addClass('entry-searchable');
        } else {
            entry.removeClass('entry-searchable');
        }

        $(this).closest('.term-section').find('.site-searchable').prop('checked', setting);

        return true;
    });

    $('.searchable-checkbox').on('change', function () {
        var entry = $(this).closest('.manage-searchable-entry');
        if ($(this).prop('checked')) {
            entry.addClass('entry-searchable');
        } else {
            entry.removeClass('entry-searchable');
        }

        // We might need to check/uncheck the term's checkbox too
        update_term_state($(this).closest('.term-section'));

        return true;
    });

    $('#searchSite').click(function() { $('#sitesByTerm').slideUp(); });
    $('#searchMine').click(function() { $('#sitesByTerm').slideUp(); });
    $('#searchSpecific').click(function() { 
        isHidden=false;
        $('.searchSpecificHide').html(hider);
        $('#sitesByTerm').slideDown();
        $('#searchSpecificInner').slideDown();
    });
    $('.searchSpecificHide').click(function() {
        if(isHidden) {
            isHidden=false;
            $('.searchSpecificHide').html(hider);
            $('#searchSpecificInner').slideDown();
        } else {
            isHidden=true;
            $('.searchSpecificHide').html(shower);
            $('#searchSpecificInner').slideUp();
        }
    });

    (function () {
        // Populate the searchable input so our updates flow through
        $('#searchable_sites_form').on('submit', function () {
            $('.site-searchable:checked').each(function() {
                $('#searchable_sites_form').append('<input type="hidden" name="sites" value="'+$(this).data("site-id").trim()+'">');
            });
            return true;
        });
    }());

});
