var _BEGIN = '';
var _END = '';
var wtregex = /(^\s|\s$|\n)/

function distinct(value, index, self) {
  return self.indexOf(value) === index;
}

function roundToTwo(num) {
  var roundedNum = +(Math.round(Math.ceil(num + "e+2")) + "e-2");
  return roundedNum.toFixed(2);
}

function roundToTwoF(num) {
  var roundedNum = +(Math.round(Math.floor(num + "e+2")) + "e-2");
  return roundedNum.toFixed(2);
}

function sortByScoreAndUniqueIdentifier(a, b) {
  var zero = 0;
  var score0 = a.finalScore == null ? zero : a.finalScore;
  var score1 = b.finalScore == null ? zero : b.finalScore;
  if (score0 != score1) {
    return a.finalScore - b.finalScore;
  } else {
    if (a.agentId > b.agentId) {
      return 1;
    }
    if (b.agentId > a.agentId) {
      return -1;
    }
    return 0;
  }
}

function sheet_to_html(ws, opts) {
  var o = opts || {};
  var header = o.header != null ? o.header : _BEGIN;
  var footer = o.footer != null ? o.footer : _END;
  var out = [header];
  var r = decode_range(ws['!ref']);
  o.dense = Array.isArray(ws);
  out.push(make_html_preamble(ws, r, o));
  for (var R = r.s.r; R <= r.e.r; ++R) out.push(make_html_row(ws, r, R, o));
  out.push("</table>" + footer);
  return out.join("");
}

function decode_range(range) {
  var x = range.split(":").map(decode_cell);
  return {
    s: x[0],
    e: x[x.length - 1]
  };
}

function getTimeTaken(milliseconds) {
  var day, hour, minute, seconds;
  seconds = Math.floor(milliseconds / 1000);
  minute = Math.floor(seconds / 60);
  seconds = seconds % 60;
  hour = Math.floor(minute / 60);
  minute = minute % 60;
  day = Math.floor(hour / 24);
  hour = hour % 24;
  return {
    day: ('00' + day).slice(-2),
    hour: ('00' + hour).slice(-2),
    minute: ('00' + minute).slice(-2),
    seconds: ('00' + seconds).slice(-2)
  };
}

function decode_cell(cstr) {
  var splt = split_cell(cstr);
  return {
    c: decode_col(splt[0]),
    r: decode_row(splt[1])
  };
}

function decode_row(rowstr) {
  return parseInt(unfix_row(rowstr), 10) - 1;
}

function decode_col(colstr) {
  var c = unfix_col(colstr),
    d = 0,
    i = 0;
  for (; i !== c.length; ++i) d = 26 * d + c.charCodeAt(i) - 64;
  return d - 1;
}

function unfix_row(cstr) {
  return cstr.replace(/\$(\d+)$/, "$1");
}

function unfix_col(cstr) {
  return cstr.replace(/^\$([A-Z])/, "$1");
}

function encode_cell(cell) {
  return encode_col(cell.c) + encode_row(cell.r);
}

function encode_col(col) {
  var s = "";
  for (++col; col; col = Math.floor((col - 1) / 26)) s = String.fromCharCode(((col - 1) % 26) + 65) + s;
  return s;
}

function encode_row(row) {
  return "" + (row + 1);
}

function writextag(f, g, h) {
  return '<' + f + ((h != null) ? wxt_helper(h) : "") + ((g != null) ? (g.match(wtregex) ? ' xml:space="preserve"' : "") + '>' + g + '</' + f : "/") + '>';
}

function split_cell(cstr) {
  return cstr.replace(/(\$?[A-Z]*)(\$?\d*)/, "$1,$2").split(",");
}

function wxt_helper(h) {
  return keys(h).map(function (k) {
    return " " + k + '="' + h[k] + '"';
  }).join("");
}

function make_html_preamble(ws, R, o) {
  var out = [];
  return out.join("") + '<table style="white-space:nowrap; max-width:100%;"' + (o && o.id ? ' id="' + o.id + '"' : "") + '>';
}

function make_html_row(ws, r, R, o) {
  var M = (ws['!merges'] || []);
  var oo = [];
  for (var C = r.s.c; C <= r.e.c; ++C) {
    var RS = 0,
      CS = 0;
    for (var j = 0; j < M.length; ++j) {
      if (M[j].s.r > R || M[j].s.c > C) continue;
      if (M[j].e.r < R || M[j].e.c < C) continue;
      if (M[j].s.r < R || M[j].s.c < C) {
        RS = -1;
        break;
      }
      RS = M[j].e.r - M[j].s.r + 1;
      CS = M[j].e.c - M[j].s.c + 1;
      break;
    }
    if (RS < 0) continue;
    var coord = encode_cell({
      r: R,
      c: C
    });
    var cell = o.dense ? (ws[R] || [])[C] : ws[coord];
    var w = (cell && cell.v != null) && (cell.h || escapehtml(cell.w || (format_cell(cell), cell.w) || "")) || "";
    var border = "border: 1px solid #888888;";
    var style = "min-height: 1em; min-width: 100px;vertical-align: top;";
    var isHead = false;
    var headScope = "col";
    if (cell.s) {
      if (cell.s.fill) {
        style += "background-color: #" + cell.s.fill.fgColor.rgb.substring(2) + ";";
      }
      if (cell.s.font) {
        if (cell.s.font.bold) style += "font-weight: bold;";
        if (cell.s.font.color) style += "color: #" + cell.s.font.color.rgb.substring(2) + ";";
      }
      if (cell.s.border) {
        border = "";
        if (cell.s.border.top) border += "border-top: 1px solid #000000;";
        if (cell.s.border.bottom) border += "border-bottom: 1px solid #000000;";
        if (cell.s.border.left) border += "border-left: 1px solid #000000;";
        if (cell.s.border.right) border += "border-right: 1px solid #000000;";
      }
      if (cell.s.isHead) {
        isHead = true;
        if (cell.s.headScope) {
          headScope = cell.s.headScope;
        }
      }
    }
    if (!w) w = "&nbsp;"
    var sp = ({});
    sp.style = border + style;
    if (RS > 1) sp.rowspan = RS;
    if (CS > 1) sp.colspan = CS;
    sp.t = cell && cell.t || 'z';
    if (o.editable) w = '<span contenteditable="true">' + w + '</span>';
    if (!o.editable && !(w == "&nbsp;")) sp.tabindex = 0;
    sp.id = "sjs-" + coord;
    if (isHead) {
      sp.scope = headScope;
    }  
    oo.push(writextag(isHead ? 'th' : 'td', w, sp));
  }
  var preamble = "<tr>";
  return preamble + oo.join("") + "</tr>";
}

var decregex = /[&<>'"]/g, charegex = /[\u0000-\u0008\u000b-\u001f]/g;
var htmlcharegex = /[\u0000-\u001f]/g;

function escapehtml(text) {
  var s = text + '';
  return s.replace(decregex, function (y) {
    return rencoding[y];
  }).replace(/\n/g, "<br/>").replace(htmlcharegex, function (s) {
    return "&#x" + ("000" + s.charCodeAt(0).toString(16)).slice(-4) + ";";
  });
}

var encodings = {
  '&quot;': '"',
  '&apos;': "'",
  '&gt;': '>',
  '&lt;': '<',
  '&amp;': '&'
};

var rencoding = evert(encodings);

function evert(obj) {
  var o = ([]),
    K = keys(obj);
  for (var i = 0; i !== K.length; ++i) o[obj[K[i]]] = K[i];
  return o;
}

function keys(o) {
  var ks = Object.keys(o),
    o2 = [];
  for (var i = 0; i < ks.length; ++i)
    if (o.hasOwnProperty(ks[i])) o2.push(ks[i]);
  return o2;
}

var SSF = ({});
make_ssf(SSF);

function safe_format_cell(cell, v) {
  var q = (cell.t == 'd' && v instanceof Date);
  if (cell.z != null) try {
    return (cell.w = SSF.format(cell.z, q ? datenum(v) : v));
  } catch (e) { }
  try {
    return (cell.w = SSF.format((cell.XF || {}).numFmtId || (q ? 14 : 0), q ? datenum(v) : v));
  } catch (e) {
    return '' + v;
  }
}

function format_cell(cell, v, o) {
  if (cell == null || cell.t == null || cell.t == 'z') return "";
  if (cell.w !== undefined) return cell.w;
  if (cell.t == 'd' && !cell.z && o && o.dateNF) cell.z = o.dateNF;
  if (v == undefined) return safe_format_cell(cell, cell.v);
  return safe_format_cell(cell, v);
}

function datenum(v, date1904) {
  var epoch = v.getTime();
  if (date1904) epoch -= 1462 * 24 * 60 * 60 * 1000;
  return (epoch - dnthresh) / (24 * 60 * 60 * 1000);
}

var DENSE = null;

function sheet_add_aoa(_ws, data, opts) {
  var o = opts || {};
  var dense = _ws ? Array.isArray(_ws) : o.dense;
  if (DENSE != null && dense == null) dense = DENSE;
  var ws = _ws || (dense ? ([]) : ({}));
  var _R = 0,
    _C = 0;
  if (ws && o.origin != null) {
    if (typeof o.origin == 'number') _R = o.origin;
    else {
      var _origin = typeof o.origin == "string" ? decode_cell(o.origin) : o.origin;
      _R = _origin.r;
      _C = _origin.c;
    }
  }
  var range = ({
    s: {
      c: 10000000,
      r: 10000000
    },
    e: {
      c: 0,
      r: 0
    }
  });
  if (ws['!ref']) {
    var _range = safe_decode_range(ws['!ref']);
    range.s.c = _range.s.c;
    range.s.r = _range.s.r;
    range.e.c = Math.max(range.e.c, _range.e.c);
    range.e.r = Math.max(range.e.r, _range.e.r);
    if (_R == -1) range.e.r = _R = _range.e.r + 1;
  }
  for (var R = 0; R != data.length; ++R) {
    if (!data[R]) continue;
    if (!Array.isArray(data[R])) throw new Error("aoa_to_sheet expects an array of arrays");
    for (var C = 0; C != data[R].length; ++C) {
      if (typeof data[R][C] === 'undefined') continue;
      var cell = ({
        v: data[R][C]
      });
      var __R = _R + R,
        __C = _C + C;
      if (range.s.r > __R) range.s.r = __R;
      if (range.s.c > __C) range.s.c = __C;
      if (range.e.r < __R) range.e.r = __R;
      if (range.e.c < __C) range.e.c = __C;
      if (data[R][C] && typeof data[R][C] === 'object' && !Array.isArray(data[R][C]) && !(data[R][C] instanceof Date)) cell = data[R][C];
      else {
        if (Array.isArray(cell.v)) {
          cell.f = data[R][C][1];
          cell.v = cell.v[0];
        }
        if (cell.v === null) {
          if (cell.f) cell.t = 'n';
          else if (!o.sheetStubs) continue;
          else cell.t = 'z';
        } else if (typeof cell.v === 'number') cell.t = 'n';
        else if (typeof cell.v === 'boolean') cell.t = 'b';
        else if (cell.v instanceof Date) {
          cell.z = o.dateNF || SSF._table[14];
          if (o.cellDates) {
            cell.t = 'd';
            cell.w = SSF.format(cell.z, datenum(cell.v));
          } else {
            cell.t = 'n';
            cell.v = datenum(cell.v);
            cell.w = SSF.format(cell.z, cell.v);
          }
        } else cell.t = 's';
      }
      if (dense) {
        if (!ws[__R]) ws[__R] = [];
        ws[__R][__C] = cell;
      } else {
        var cell_ref = XLSX.utils.encode_cell(({
          c: __C,
          r: __R
        }));
        ws[cell_ref] = cell;
      }
    }
  }
  if (range.s.c < 10000000) ws['!ref'] = XLSX.utils.encode_range(range);
  return ws;
}

function stripHTML(thisString) {
  if (typeof thisString == "string") {
    return thisString.replace(/(<([^>]+)>)/ig, "");
  } else {
    return null;
  }
}

function aoa_to_sheet(data, opts) {
  return sheet_add_aoa(null, data, opts);
}

function book_append_sheet(wb, ws, name) {
  if (!name)
    for (var i = 1; i <= 0xFFFF; ++i)
      if (wb.SheetNames.indexOf(name = "Sheet" + i) == -1) break;
  if (!name) throw new Error("Too many worksheets");
  check_ws_name(name);
  if (wb.SheetNames.indexOf(name) >= 0) throw new Error("Worksheet with name |" + name + "| already exists!");

  wb.SheetNames.push(name);
  wb.Sheets[name] = ws;
};

var WorkBook = function () {
  this.SheetNames = [];
  this.Sheets = {};
};

var badchars = "][*?\/\\".split("");

function check_ws_name(n, safe) {
  if (n.length > 31) {
    if (safe) return false;
    throw new Error("Sheet names cannot exceed 31 chars");
  }
  var _good = true;
  badchars.forEach(function (c) {
    if (n.indexOf(c) == -1) return;
    if (!safe) throw new Error("Sheet name cannot contain : \\ / ? * [ ]");
    _good = false;
  });
  return _good;
}

function s2ab(s) {
  var buf = new ArrayBuffer(s.length);
  var view = new Uint8Array(buf);
  for (var i = 0; i != s.length; ++i) view[i] = s.charCodeAt(i) & 0xFF;
  return buf;
}