import {SakaiElement} from "./sakai-element.js";
import {SakaiPager} from "./sakai-pager.js";
import {html} from "./assets/lit-element/lit-element.js";
import {unsafeHTML} from "./assets/lit-html/directives/unsafe-html.js";

class SakaiSearch extends SakaiElement {

  constructor() {

    super();

    this.iconMapping = {
      "announcement": "icon-sakai--sakai-announcements",
      "assignments": "icon-sakai--sakai-assignment-grades",
      "chat": "icon-sakai--sakai-chat",
      "forums": "icon-sakai--sakai-forums",
      "lessons": "icon-sakai--sakai-lessonbuildertool",
      "commons": "icon-sakai--sakai-commons",
    };

    this.searchTerms = sessionStorage.getItem("searchterms") || "";
    this.results = JSON.parse(sessionStorage.getItem("searchresults") || "[]");
    this.currentPageIndex = parseInt(sessionStorage.getItem("currentpageindex") || "0");

    this.showField = this.searchTerms.length > 3 && this.results.length > 0;

    this.loadTranslations("search").then(t => {
      this.i18n = t;
      this.toolNameMapping = {
        "announcement": this.i18n["toolname_announcement"],
        "assignments": this.i18n["toolname_assignment"],
        "chat": this.i18n["toolname_chat"],
        "forums": this.i18n["toolname_forum"],
        "lessons": this.i18n["toolname_lesson"],
        "commons": this.i18n["toolname_commons"],
      };
    });
  }

  static get properties() {

    return {
      showField: Boolean,
      results: Array,
      pageSize: { attribute: "page-size", type: Number },
      i18n: Object,
    };
  }

  set pageSize(newValue) {

    this._pageSize = newValue;
    this.initSetsOfResults(this.results);
  }

  get pageSize() { return this._pageSize; }

  shouldUpdate(changed) {
    return this.i18n;
  }

  render() {

    return html`
      <div class="sakai-search-input">
        ${this.showField ? html`
            <input type="text" id="sakai-search-input" tabindex="0" @keyup=${this.search} .value=${this.searchTerms} placeholder="${this.i18n["search_placeholder"]}" aria-label="${this.i18n["search_placeholder"]}"/>
          ` : ""}
        <a href="javascript:;" @click=${this.toggleField} title="${this.i18n["search_tooltip"]}"><span class="icon-sakai--sakai-search"></span></a>
      </div>
      ${this.results.length > 0 && this.showField ? html`
        <div class="sakai-search-results" tabindex="1">
          ${this.currentPageOfResults.map(r => html`
          <div class="search-result-container">
            <a href="${r.url}">
              <div>
                <i class="search-result-tool-icon ${this.iconMapping[r.tool]}" title="${this.toolNameMapping[r.tool]}"></i>
                <span class="search-result-toolname">${this.toolNameMapping[r.tool]}</span>
                <span>${this.i18n["from_site"]}</span>
                <span class="search-result-site-title">${r.siteTitle}</span>
              </div>
              <div>
                <span class="search-result-title-label">${this.i18n["search_result_title"]}</span><span class="search-result-title">${r.title}</span>
              </div>
              <div class="search-result">${unsafeHTML(r.searchResult)}</div>
            </a>
          </div>
          `)}
        <sakai-pager total-things="${this.results.length}" page-size="${this.pageSize}" @page-clicked=${this.pageClicked}></sakai-pager>
        </div>
        ` : ""}
    `;
  }

  toggleField() {

    this.showField = !this.showField;
    if (!this.showField) {
      this.clear();
    }

    this.requestUpdate();

    this.updateComplete.then(() => { if (this.showField) this.querySelector("#sakai-search-input").focus(); });
  }

  clear() {

    sessionStorage.removeItem("searchterms");
    sessionStorage.removeItem("searchresults");
    this.results = [];
    this.searchTerms = "";
    this.requestUpdate();
  }

  search(e) {

    var keycode = e.keyCode ? e.keyCode : e.which;
    if (keycode == "13" && e.target.value.length > 3) {
	    // Call UVACollab Search UI in modal
	    var searchTerms = $('#sakai-search-input').val();
	    var iframe = $('<iframe frameborder="0" marginwidth="0" marginheight="0" allowfullscreen></iframe>');
	    var dialog = $("<div></div>").append(iframe).appendTo("body").dialog({
		    autoOpen: false,
		    modal: true,
		    draggable: false,
		    resizable: false,
		    width: "auto",
		    height: "auto",
		    close: function () {
			    iframe.attr("src", "");
		    }
	    });
	    iframe.attr({width: (window.innerWidth-100),height: (window.innerHeight-100), src: "/ui/search?type=grouped&singleSiteMode=false&siteIds=any&q="+searchTerms+"&pageIndex=1&pageSize=5"});
            dialog.dialog({"title": "Search Results","modal": true,"beforeClose": function(e,u){$("BODY").css("overflow", "auto");}} ).dialog("open");
            $(".ui-dialog").css("z-index", "9999");
	    $("ui-dialog-titlebar-close").attr('tabindex',1);
            iframe.focus();
            $("BODY").css("overflow", "hidden");
    } else {
      this.clear();
    }
  }

  initSetsOfResults(results) {

    this.setsOfResults = [];

    if (results.length < this.pageSize) {
      this.setsOfResults.push(results);
    } else {
      let i = 0;
      while (i < results.length) {
        if ((i + this.pageSize) < results.length) {
          this.setsOfResults.push(results.slice(i, i + this.pageSize));
        } else {
          this.setsOfResults.push(results.slice(i));
        }
        i = i + this.pageSize;
      }
    }

    this.currentPageIndex = 0;

    this.currentPageOfResults = this.setsOfResults[this.currentPageIndex];

    this.requestUpdate();
  }

  pageClicked(e) {

    this.currentPageIndex = parseInt(e.detail.page) - 1;
    this.currentPageOfResults = this.setsOfResults[this.currentPageIndex];
    this.requestUpdate();
    sessionStorage.setItem("currentpageindex", this.currentPageIndex);
  }
}

customElements.define("sakai-search", SakaiSearch);
