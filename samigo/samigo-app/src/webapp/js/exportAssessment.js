var questions = {};
var questionIds = [];
var responses = {};
var students = {};
var sectionTitles = {};
var currentTab;

var MULTIPLE_CHOICE = 1;
var MULTIPLE_CORRECT = 2;
var MULTIPLE_CHOICE_SURVEY = 3;
var TRUE_FALSE = 4;
var ESSAY_QUESTION = 5;
var FILE_UPLOAD = 6;
var AUDIO_RECORDING = 7;
var FILL_IN_BLANK = 8;
var MATCHING = 9;
var FILL_IN_NUMERIC = 11;
var MULTIPLE_CORRECT_SINGLE_SELECTION = 12;
var MATRIX_CHOICES_SURVEY = 13;
var EXTENDED_MATCHING_ITEMS = 14;
var CALCULATED_QUESTION = 15;

var exportPages = {};

function decodeHTML(html) {
  var txt = document.createElement('textarea');
  txt.innerHTML = html;
  return txt.value;
};

function otherTypeMessage(questionType, selectionText, sheet) {
  if (questionType == FILE_UPLOAD) return samigoStrings.export_file_response;
  if (questionType == AUDIO_RECORDING) return samigoStrings.export_audio_response;
  if (questionType == MULTIPLE_CHOICE_SURVEY) {
    selectionText = samigoStrings[selectionText];
  }
  if (questionType == CALCULATED_QUESTION && sheet == "QUESTION") {
    if (selectionText.includes("{")) {
      // If it's a formula
      return selectionText.replace("|", "| Tolerance: ").replace(",", ", Decimal Places: ");
    } else {
      // If it's a variable
      return "Min: " + selectionText.replace(",", ", Decimal Places: ").replace("|", ", Max: ")
    }
  }
  return selectionText;
}

function analyzeItem(questionType) {
  if (questionType == ESSAY_QUESTION) return false;
  if (questionType == FILE_UPLOAD) return false;
  if (questionType == AUDIO_RECORDING) return false;
  return true;
}

function selectionText(questionType) {
  if (questionType == FILL_IN_BLANK) return samigoStrings.export_blank;
  if (questionType == FILL_IN_NUMERIC) return samigoStrings.export_blank;
  if (questionType == CALCULATED_QUESTION) return samigoStrings.export_blank;
  return samigoStrings.export_selection;
}

function showOptionRow(questionType) {
  if (questionType == TRUE_FALSE) return false;
  if (questionType == MULTIPLE_CHOICE) return false;
  if (questionType == MULTIPLE_CORRECT) return false;
  if (questionType == MULTIPLE_CORRECT_SINGLE_SELECTION) return false;
  if (questionType == ESSAY_QUESTION) return false;
  if (questionType == FILE_UPLOAD) return false;
  if (questionType == AUDIO_RECORDING) return false;
  if (questionType == FILL_IN_BLANK) return false;
  if (questionType == FILL_IN_NUMERIC) return false;
  if (questionType == MULTIPLE_CHOICE_SURVEY) return false;
  if (questionType == CALCULATED_QUESTION) return false;
  return true;
}

function showLabelColumn(questionType) {
  if (questionType == TRUE_FALSE) return false;
  if (questionType == ESSAY_QUESTION) return false;
  if (questionType == FILE_UPLOAD) return false;
  if (questionType == AUDIO_RECORDING) return false;
  if (questionType == FILL_IN_BLANK) return false;
  if (questionType == FILL_IN_NUMERIC) return false;
  if (questionType == CALCULATED_QUESTION) return false;
  if (questionType == MATRIX_CHOICES_SURVEY) return false;
  if (questionType == MULTIPLE_CHOICE_SURVEY) return false;
  return true;
}

function showTextColumn(questionType) {
  if (questionType == FILE_UPLOAD) return false;
  if (questionType == AUDIO_RECORDING) return false;
  return true;
}

function showCorrectnessColumn(questionType, sheet) {
  if (questionType == ESSAY_QUESTION) return false;
  if (questionType == FILE_UPLOAD) return false;
  if (questionType == AUDIO_RECORDING) return false;
  if (questionType == MATRIX_CHOICES_SURVEY) return false;
  if (questionType == MULTIPLE_CHOICE_SURVEY) return false;
  if (questionType == CALCULATED_QUESTION && sheet == "QUESTION") return false;
  return true;
}

function showScore(questionType) {
  if (questionType == MULTIPLE_CHOICE_SURVEY) return false;
  return true;
}

function useMainText(questionType) {
  if (questionType == FILL_IN_NUMERIC) return true;
  if (questionType == ESSAY_QUESTION) return true;
  if (questionType == CALCULATED_QUESTION) return true;
  if (questionType == FILL_IN_BLANK) return true;
  return false;
}

function analyzeItemLevel(questionType) {
  if (questionType == TRUE_FALSE) return true;
  if (questionType == FILL_IN_BLANK) return true;
  if (questionType == MULTIPLE_CHOICE) return true;
  if (questionType == MULTIPLE_CORRECT) return true;
  if (questionType == MULTIPLE_CORRECT_SINGLE_SELECTION) return true;
  return false;
}

function highlightCorrect(questionType) {
  if (questionType == TRUE_FALSE) return true;
  if (questionType == MULTIPLE_CHOICE) return true;
  if (questionType == MULTIPLE_CORRECT) return true;
  if (questionType == MULTIPLE_CORRECT_SINGLE_SELECTION) return true;
  if (questionType == CALCULATED_QUESTION) return true;
  return false;
}

var cell_colors = {
  student_even: "ffcacaca",
  student_odd: "ffe4e4e4",
  question_odd: {
    background: "ff3683b9",
    headFont: {
      color: {
        rgb: "ffffffff"
      },
      bold: true
    },
    subFont: {
      color: {
        rgb: "ffffffff"
      }
    },
    even: "ffb2cde2",
    odd: "ffd8e5f0"
  },
  question_even: {
    background: "ff365db9",
    headFont: {
      color: {
        rgb: "ffffffff"
      },
      bold: true
    },
    subFont: {
      color: {
        rgb: "ffffffff"
      }
    },
    even: "ffb2bfe2",
    odd: "ffd8def0"
  },
  info_block: {
    background: "ffc1d6eb"
  }
}

var cellBorder = {
  top: {
    style: "thin"
  },
  bottom: {
    style: "thin"
  },
  left: {
    style: "thin"
  },
  right: {
    style: "thin"
  }
}

var questionAnalysis = {};

var alphaChars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';

function buildExport() {

  if (!$("#questionDetails").prop("checked")) {
    $("#includeCorr").hide();
    $("#includeCorrLabel").hide();
  } else {
    $("#includeCorr").show();
    $("#includeCorrLabel").show();
  }

  var sectionSeparator = 2
  var showOverall = true;

  // Clear any existing sheet data
  exportPages = {};

  exportPages['overallPage'] = {
    title: samigoStrings.export_overview,
    merges: [],
    sheet: [],
    row: 0,
    htMerges: [],
    styles: []
  };
  exportPages['responsePage'] = {
    title: samigoStrings.export_stu_responses,
    merges: [],
    sheet: [],
    row: 0,
    htMerges: [],
    styles: []
  };
  exportPages['questionPage'] = {
    title: samigoStrings.export_question_detail,
    merges: [],
    sheet: [],
    row: 0,
    htMerges: [],
    styles: []
  };
  exportPages['itemPage'] = {
    title: samigoStrings.export_item_analysis,
    merges: [],
    sheet: [],
    row: 0,
    htMerges: [],
    styles: []
  };


  // Generate infoblock section
  if ($("#infoBlock").prop("checked")) {
    loadingMessage("Generate Info Block");
    for (exportPageKey of Object.keys(exportPages)) {
      exportPage = exportPages[exportPageKey];
      var headerString = samigoStrings.export_title + " " + assessmentData.title + "\n" +
        samigoStrings.export_id + " " + assessmentData["id"] + "\n" +
        samigoStrings.export_creator + " " + assessmentData["created-by"] + "\n" +
        samigoStrings.export_creation_time + " " + new Date(assessmentData["created-date"]).toString() + "\n" +
        samigoStrings.export_site + " " + assessmentData["owner-site"] + "\n" +
        samigoStrings.export_total_points + " " + assessmentData["total-score"]

      exportPage.sheet.push([headerString]);
      exportPage.styles.push({
        row: 0,
        column: 0,
        style: {
          border: cellBorder,
          fill: {
            patternType: "solid",
            fgColor: {
              rgb: cell_colors.info_block.background
            }
          }
        }
      });
      exportPage.row++;
      exportPage.sheet.push([]);
      exportPage.row++;
      exportPage.sheet.push([]);
      exportPage.row++;
      exportPage.sheet.push([]);
      exportPage.row++;
      exportPage.sheet.push([]);
      exportPage.row++;
      exportPage.sheet.push([]);
      exportPage.row++;
      // 2 row seperation after infoblock
      for (i = 0; i < sectionSeparator; i++) {
        exportPage.sheet.push([]);
        exportPage.row++;
      }

      exportPage.merges.push({
        s: {
          r: 0,
          c: 0
        },
        e: {
          r: 5,
          c: 5
        }
      });
    }
  }

  var topResultsRow = exportPage.row;
  var currentResultsCol = 0;

  var oneLine = !$("#oneLine").prop("checked");

  ////
  // Item Analysis Sheet Headers
  ////
  if ($("#itemAnalysis").prop("checked")) {
    loadingMessage("Setup Item Analysis");
    var itemPage = exportPages["itemPage"];
    var itemHeader = [];
    var itemSubHeader = [];
    var cellStyle = cell_colors.question_even
    var backgroundColor = cellStyle.background;
    var headFont = cellStyle.headFont;
    var subFont = cellStyle.subFont;
    var headStyle = {
      border: cellBorder,
      font: headFont,
      isHead: true,
      headScope: "colgroup",
      fill: {
        patternType: "solid",
        fgColor: {
          rgb: backgroundColor
        }
      }
    };
    var subStyle = {
      border: cellBorder,
      font: subFont,
      isHead: true,
      fill: {
        patternType: "solid",
        fgColor: {
          rgb: backgroundColor
        }
      }
    };
    itemHeader.push(samigoStrings.question);
    itemHeader.push(samigoStrings.export_question_inst);
    itemHeader.push(samigoStrings.stats_num_responses);
    itemHeader.push(samigoStrings.objPercent);
    itemHeader.push("");
    itemHeader.push("");
    itemHeader.push(samigoStrings.export_discriminator);
    itemHeader.push(samigoStrings.frequency);
    for (i = 0; i < maxItems; i++) {
      itemHeader.push("");
    }
    itemPage.sheet.push(itemHeader);
    itemPage.merges.push({
      s: {
        r: itemPage.row,
        c: 3
      },
      e: {
        r: itemPage.row,
        c: 5
      }
    });

    itemPage.merges.push({
      s: {
        r: itemPage.row,
        c: itemHeader.length - maxItems - 1
      },
      e: {
        r: itemPage.row,
        c: itemHeader.length - 1
      }
    });

    itemPage.merges.push({
      s: {
        r: itemPage.row,
        c: 0
      },
      e: {
        r: itemPage.row + 1,
        c: 0
      }
    });

    itemPage.merges.push({
      s: {
        r: itemPage.row,
        c: 1
      },
      e: {
        r: itemPage.row + 1,
        c: 1
      }
    });

    itemPage.merges.push({
      s: {
        r: itemPage.row,
        c: 2
      },
      e: {
        r: itemPage.row + 1,
        c: 2
      }
    });

    itemPage.merges.push({
      s: {
        r: itemPage.row,
        c: 6
      },
      e: {
        r: itemPage.row + 1,
        c: 6
      }
    });

    for (i = 0; i < itemHeader.length; i++) {
      itemPage.styles.push({
        row: itemPage.row,
        column: i,
        style: headStyle
      });
    }
    itemPage.row++;

    itemSubHeader.push("");
    itemSubHeader.push("");
    itemSubHeader.push("");
    itemSubHeader.push(samigoStrings.whole_group);
    itemSubHeader.push(samigoStrings.upper_pct);
    itemSubHeader.push(samigoStrings.lower_pct);
    itemSubHeader.push("");
    itemSubHeader.push(samigoStrings.no_answer);
    for (i = 0; i < maxItems; i++) {
      itemSubHeader.push(alphaChars.charAt(i));
    }
    itemPage.sheet.push(itemSubHeader);
    for (i = 0; i < itemSubHeader.length; i++) {
      itemPage.styles.push({
        row: itemPage.row,
        column: i,
        style: subStyle
      });
    }
    itemPage.row++;

  } else {
    delete exportPages.itemPage;
  }



  // Loop through sequence sorted array of sections
  for (questionSectionIndex = 0; questionSectionIndex < questionIds.length; questionSectionIndex++) {
    loadingMessage("Generate Sheets Analysis for Part " + (questionSectionIndex + 1));
    ////
    // Display Item Analysis
    ////
    if ($("#itemAnalysis").prop("checked")) {
      for (questionIndex = 0; questionIndex < questionIds[questionSectionIndex].length; questionIndex++) {
        var thisRow = [];
        var questionType = questions[questionIds[questionSectionIndex][questionIndex]].questionType;
        var thisRowData = questionAnalysis[questionIds[questionSectionIndex][questionIndex]];
        thisRow.push("" + thisRowData.label);
        thisRow.push("" + thisRowData.instruction);
        thisRow.push("" + thisRowData.responses.length);
        thisRow.push("" + thisRowData.wholeGroup);
        thisRow.push("" + thisRowData.upperPercent);
        thisRow.push("" + thisRowData.lowerPercent);
        thisRow.push("" + thisRowData.discrim);
        boldItems = [];
        for (i = 0; i < maxItems + 1; i++) {
          var thisItem = (thisRowData.frequency.values[i] != null) ? ("" + thisRowData.frequency.values[i]) : "";
          if (thisRowData.frequency.correct[i]) {
            boldItems.push(thisRow.length);
          }
          thisRow.push(thisItem);
        }
        if (analyzeItem(questionType)) {
          itemPage.sheet.push(thisRow);
          var rowColor = questionIndex % 2 == 0 ? cell_colors.student_odd : cell_colors.student_even;
          var rowStyle = {
            border: cellBorder,
            fill: {
              patternType: "solid",
              fgColor: {
                rgb: rowColor
              }
            }
          };
          var boldStyle = {
            font: { bold: true },
            border: cellBorder,
            fill: {
              patternType: "solid",
              fgColor: {
                rgb: rowColor
              }
            }
          };
          for (i = 0; i < thisRow.length; i++) {
            itemPage.styles.push({
              row: itemPage.row,
              column: i,
              style: (boldItems.includes(i) ? boldStyle : rowStyle)
            });
          }
          itemPage.row++;
        }
      }
    }

    ////
    // Student Responses Sheet
    ////
    var responsePage = exportPages["responsePage"];
    var overallPage = exportPages["overallPage"];
    // Generate response sections
    // Create section header
    var cellStyle = cell_colors.question_even
    var backgroundColor = cellStyle.background;
    var headFont = cellStyle.headFont;
    var subFont = cellStyle.subFont;
    var headStyle = {
      border: cellBorder,
      font: headFont,
      isHead: true,
      headScope: "colgroup",
      fill: {
        patternType: "solid",
        fgColor: {
          rgb: backgroundColor
        }
      }
    };
    var subStyle = {
      border: cellBorder,
      font: subFont,
      isHead: true,
      fill: {
        patternType: "solid",
        fgColor: {
          rgb: backgroundColor
        }
      }
    };
    var sectionHeader = [];
    var showComments = $("#showComments").prop("checked");

    if ($("#overviewResponses").prop("checked")) {
      if (showOverall) {
        showOverall = false;
        var colCount = 8;
        if (assessmentData.anonymous) colCount -= 3;
        var totalsHeader = [];
        var totalsSectionHeader = [];
        totalsSectionHeader.push(samigoStrings.export_overall_results);
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        totalsSectionHeader.push("");
        if (showComments) {
          totalsSectionHeader.push("");
          colCount++;
        }
        overallPage.merges.push({
          s: {
            r: overallPage.row,
            c: 0
          },
          e: {
            r: overallPage.row,
            c: colCount
          }
        });

        for (i = 0; i < colCount + 1; i++) {
          overallPage.styles.push({
            row: overallPage.row,
            column: 0 + i,
            style: headStyle
          });
        }

        if (assessmentData.anonymous) {
          totalsHeader.push(samigoStrings.export_response_id);
        } else {
          totalsHeader.push(samigoStrings.export_last_name);
          totalsHeader.push(samigoStrings.export_first_name);
          totalsHeader.push(samigoStrings.export_user_name);
        }
        if (!assessmentData.anonymous) totalsHeader.push(samigoStrings.export_submission_order);
        totalsHeader.push(samigoStrings.export_total_score);
        totalsHeader.push(samigoStrings.export_time_start);
        totalsHeader.push(samigoStrings.export_time_end);
        totalsHeader.push(samigoStrings.export_time_taken);
        totalsHeader.push(samigoStrings.export_number_correct);
        if (showComments) {
          totalsHeader.push(samigoStrings.export_assessment_comment);
        }

        for (i = 0; i < totalsHeader.length; i++) {
          overallPage.styles.push({
            row: overallPage.row + 1,
            column: i,
            style: subStyle
          });
        }

        overallPage.sheet.push(totalsSectionHeader);
        overallPage.row++;
        overallPage.sheet.push(totalsHeader);
        overallPage.row++;

        // Loop through users and add rows for overal score
        var stuColor = 0;
        for (userName of Object.keys(responses)) {
          stuColor++;
          var firstRow, lastRow;
          var thisStudent = students[userName];
          var studentColor = stuColor % 2 == 0 ? cell_colors.student_odd : cell_colors.student_even;
          var studentCellStyle = {
            border: cellBorder,
            fill: {
              patternType: "solid",
              fgColor: {
                rgb: studentColor
              }
            }
          };
          if (responses[userName].length == 0) {
            var totals = [];
            if (assessmentData.anonymous) {
              totals.push("");
            } else {
              totals.push(thisStudent["last-name"]);
              totals.push(thisStudent["first-name"]);
              totals.push(thisStudent["user-name"]);
            }
            totals.push(samigoStrings.export_no_sub);
            totals.push("");
            totals.push("");
            totals.push("");
            totals.push("");
            totals.push("");
            if (showComments) {
              totals.push("");
            }
            for (i = 0; i < totals.length; i++) {
              overallPage.styles.push({
                row: overallPage.row,
                column: i,
                style: studentCellStyle
              });
            }
            overallPage.sheet.push(totals);
            overallPage.row++;
          }
          var first = true;
          for (responseIndex = 0; responseIndex < responses[userName].length; responseIndex++) {
            var thisResponse = responses[userName][responseIndex];
            // Only add user details for first student response, 
            var totals = [];
            if (first) {
              if (assessmentData.anonymous) {
                totals.push(thisResponse["id"]);
              } else {
                totals.push(thisStudent["last-name"]);
                totals.push(thisStudent["first-name"]);
                totals.push(thisStudent["user-name"]);
              }
              first = false;
              firstRow = overallPage.row;
              lastRow = overallPage.row;
            } else {
              if (assessmentData.anonymous) {
                totals.push(thisResponse["id"]);
              } else {
                totals.push("");
                totals.push("");
                totals.push("");
              }
              lastRow = overallPage.row;
            }
            if (!assessmentData.anonymous) totals.push(thisResponse["submission-order"]);
            totals.push(roundToTwo(thisResponse["final-score"]));
            totals.push(thisResponse["time-start"]);
            totals.push(thisResponse["time-end"]);
            totals.push(thisResponse["time-taken"]);
            totals.push("" + thisResponse["num-correct"]);
            if (showComments) {
              totals.push(thisResponse.comment);
            }
            for (i = 0; i < totals.length; i++) {
              overallPage.styles.push({
                row: overallPage.row,
                column: i,
                style: studentCellStyle
              });
            }
            overallPage.sheet.push(totals);
            overallPage.row++;
          }
          if (firstRow < lastRow) {
            overallPage.merges.push({
              s: {
                r: firstRow,
                c: 0
              },
              e: {
                r: lastRow,
                c: 0
              }
            });
            overallPage.merges.push({
              s: {
                r: firstRow,
                c: 1
              },
              e: {
                r: lastRow,
                c: 1
              }
            });
            overallPage.merges.push({
              s: {
                r: firstRow,
                c: 2
              },
              e: {
                r: lastRow,
                c: 2
              }
            });
          }
        }
      }
    } else {
      delete exportPages.overallPage;
    }

    if ($("#studentResponses").prop("checked")) {
      if (oneLine) {
        responsePage.row = topResultsRow;
      }

      // Parts or Questions responses here
      var colCount = 4;
      if (assessmentData.anonymous) colCount -= 3;
      sectionHeader.push(sectionTitles[questionSectionIndex] + " " + samigoStrings.export_stu_responses);
      sectionHeader.push("");
      if (!assessmentData.anonymous) {
        sectionHeader.push("");
        sectionHeader.push("");
        sectionHeader.push("");
      }
      responsePage.merges.push({
        s: {
          r: responsePage.row,
          c: currentResultsCol
        },
        e: {
          r: responsePage.row,
          c: currentResultsCol + colCount
        }
      });
      for (i = 0; i < colCount + 1; i++) {
        responsePage.styles.push({
          row: responsePage.row,
          column: currentResultsCol + i,
          style: headStyle
        });
      }
      // Create responses header
      var responsesHeader = [];
      if (assessmentData.anonymous) {
        responsesHeader.push(samigoStrings.export_response_id);
      } else {
        responsesHeader.push(samigoStrings.export_last_name);
        responsesHeader.push(samigoStrings.export_first_name);
        responsesHeader.push(samigoStrings.export_user_name);
      }
      if (!assessmentData.anonymous) responsesHeader.push(samigoStrings.export_submission_order);
      responsesHeader.push(samigoStrings.export_part_score);
      for (i = 0; i < responsesHeader.length; i++) {
        responsePage.styles.push({
          row: responsePage.row + 1,
          column: currentResultsCol + i,
          style: subStyle
        });
      }
      var cols = currentResultsCol + colCount + 1;
      // Loop through questions in section, add to the header
      for (questionIndex = 0; questionIndex < questionIds[questionSectionIndex].length; questionIndex++) {
        var currentQuestion = questions[questionIds[questionSectionIndex][questionIndex]];
        var cellStyle = questionIndex % 2 == 0 ? cell_colors.question_odd : cell_colors.question_even;
        var backgroundColor = cellStyle.background;
        var headFont = cellStyle.headFont;
        var subFont = cellStyle.subFont;
        var headStyle = {
          border: cellBorder,
          font: headFont,
          isHead: true,
          headScope: "colgroup",
          fill: {
            patternType: "solid",
            fgColor: {
              rgb: backgroundColor
            }
          }
        };
        var subStyle = {
          border: cellBorder,
          font: subFont,
          isHead: true,
          fill: {
            patternType: "solid",
            fgColor: {
              rgb: backgroundColor
            }
          }
        };
        var mergeCount = 0;
        sectionHeader.push(questions[questionIds[questionSectionIndex][questionIndex]].questionNum);
        sectionHeader.push("");
        sectionHeader.push("");
        if (showComments) {
          sectionHeader.push("");
        }
        responsePage.merges.push({
          s: {
            r: responsePage.row,
            c: cols
          },
          e: {
            r: responsePage.row,
            c: cols + (showComments ? 3 : 2)
          }
        });
        for (i = 0; i < (showComments ? 4 : 3); i++) {
          responsePage.styles.push({
            row: responsePage.row,
            column: cols + i,
            style: headStyle
          });
        }
        // Response Column
        responsesHeader.push(samigoStrings.export_response);
        // Correctness Column
        if (showCorrectnessColumn(currentQuestion.questionType, "RESPONSE")) {
          responsesHeader.push(samigoStrings.export_correctness);
          responsePage.styles.push({
            row: responsePage.row + 1,
            column: cols + 1,
            style: subStyle
          });
        } else {
          responsesHeader.push("");
          mergeCount++;
        }
        // Score Column
        if (showScore(currentQuestion.questionType)) {
          responsesHeader.push(samigoStrings.export_score);
          responsePage.styles.push({
            row: responsePage.row + 1,
            column: cols + 2,
            style: subStyle
          });
        } else {
          responsesHeader.push("");
          mergeCount++;
        }
        // Comments Column
        if (showComments) {
          responsesHeader.push(samigoStrings.export_comments);
        }
        if (mergeCount > 0) {
          responsePage.merges.push({
            s: {
              r: responsePage.row + 1,
              c: cols
            },
            e: {
              r: responsePage.row + 1,
              c: cols + mergeCount
            }
          });
        }
        responsePage.styles.push({
          row: responsePage.row + 1,
          column: cols,
          style: subStyle
        });
        responsePage.styles.push({
          row: responsePage.row + 1,
          column: cols + (showComments ? 3 : 2),
          style: subStyle
        });
        cols += (showComments ? 4 : 3);
      }
      if (oneLine) {
        if (!responsePage.sheet[responsePage.row]) {
          responsePage.sheet[responsePage.row] = [];
        }
        responsePage.sheet[responsePage.row] = responsePage.sheet[responsePage.row].concat(sectionHeader);
      } else {
        responsePage.sheet.push(sectionHeader);
      }
      responsePage.row++;
      if (oneLine) {
        if (!responsePage.sheet[responsePage.row]) {
          responsePage.sheet[responsePage.row] = [];
        }
        responsePage.sheet[responsePage.row] = responsePage.sheet[responsePage.row].concat(responsesHeader);
      } else {
        responsePage.sheet.push(responsesHeader);
      }
      responsePage.row++;
      // Loop through users and add rows for responses
      stuColor = 0;
      var col = 0;
      for (userName of Object.keys(responses)) {
        stuColor++;
        var first = true;
        var firstRow, lastRow;
        var thisStudent = students[userName];
        var studentColor = stuColor % 2 == 0 ? cell_colors.student_odd : cell_colors.student_even;
        var studentCellStyle = {
          border: cellBorder,
          fill: {
            patternType: "solid",
            fgColor: {
              rgb: studentColor
            }
          }
        };
        // Populate values for students with no response
        if (responses[userName].length == 0) {
          var response = [];
          if (assessmentData.anonymous) {
            response.push("N/A");
          } else {
            response.push(thisStudent["last-name"]);
            response.push(thisStudent["first-name"]);
            response.push(thisStudent["user-name"]);
          }
          response.push(samigoStrings.export_no_sub);
          if (!assessmentData.anonymous) response.push("");
          for (i = 0; i < response.length; i++) {
            responsePage.styles.push({
              row: responsePage.row,
              column: currentResultsCol + i,
              style: studentCellStyle
            });
          }
          for (questionIndex = 0; questionIndex < questionIds[questionSectionIndex].length; questionIndex++) {
            var currentQuestion = questions[questionIds[questionSectionIndex][questionIndex]];
            var backgroundSet = questionIndex % 2 == 0 ? cell_colors.question_odd : cell_colors.question_even;
            var backgroundColor = stuColor % 2 == 0 ? backgroundSet.odd : backgroundSet.even;
            var questionStyle = {
              border: cellBorder,
              fill: {
                patternType: "solid",
                fgColor: {
                  rgb: backgroundColor
                }
              }
            };
            col = currentResultsCol + (colCount + 1) + ((showComments ? 4 : 3) * questionIndex);
            var mergeCount = 0;
            response.push(samigoStrings.no_answer);
            // Correctness Column
            if (showCorrectnessColumn(currentQuestion.questionType, "RESPONSE")) {
              response.push(samigoStrings.no_answer);
              responsePage.styles.push({
                row: responsePage.row,
                column: col + 1,
                style: questionStyle
              });
            } else {
              response.push(samigoStrings.no_answer);
              mergeCount++;
            }
            // Score Column
            if (showScore(currentQuestion.questionType)) {
              response.push(samigoStrings.no_answer);
              responsePage.styles.push({
                row: responsePage.row,
                column: col + 2,
                style: questionStyle
              });
            } else {
              response.push(samigoStrings.no_answer);
              mergeCount++;
            }
            // Comments Column
            if (showComments) {
              response.push("");
              responsePage.styles.push({
                row: responsePage.row,
                column: col + 3,
                style: questionStyle
              });
            }
            if (mergeCount > 0) {
              responsePage.merges.push({
                s: {
                  r: responsePage.row,
                  c: col
                },
                e: {
                  r: responsePage.row,
                  c: col + mergeCount
                }
              });
            }
            responsePage.styles.push({
              row: responsePage.row,
              column: col,
              style: questionStyle
            });
          }
          if (oneLine) {
            if (!responsePage.sheet[responsePage.row]) {
              responsePage.sheet[responsePage.row] = [];
            }
            responsePage.sheet[responsePage.row] = responsePage.sheet[responsePage.row].concat(response);
          } else {
            responsePage.sheet.push(response);
          }
          responsePage.row++;
        }
        // Loop over responses for students with responses
        for (responseIndex = 0; responseIndex < responses[userName].length; responseIndex++) {
          var thisResponse = responses[userName][responseIndex];
          // Only add user details for first student response, 
          if (first) {
            var response = [];
            if (assessmentData.anonymous) {
              response.push(thisResponse["id"]);
            } else {
              response.push(thisStudent["last-name"]);
              response.push(thisStudent["first-name"]);
              response.push(thisStudent["user-name"]);
            }
            if (!assessmentData.anonymous) response.push(thisResponse["submission-order"]);
            response.push(roundToTwo(thisResponse.finalScore));

            first = false;
            firstRow = responsePage.row;
            lastRow = responsePage.row;
          } else {
            var response = [];
            if (assessmentData.anonymous) {
              response.push(thisResponse["id"]);
            } else {
              response.push("");
              response.push("");
              response.push("");
            }
            if (!assessmentData.anonymous) response.push(thisResponse["submission-order"]);
            response.push(roundToTwo(thisResponse["final-score"]));
            lastRow = responsePage.row;
          }
          for (i = 0; i < response.length; i++) {
            responsePage.styles.push({
              row: responsePage.row,
              column: currentResultsCol + i,
              style: studentCellStyle
            });
          }
          // Loop through questions, insert result.
          var partScore = 0;
          for (questionIndex = 0; questionIndex < questionIds[questionSectionIndex].length; questionIndex++) {
            var currentQuestion = questions[questionIds[questionSectionIndex][questionIndex]];
            var currentResponse;
            if (thisResponse.responses[questionIds[questionSectionIndex][questionIndex]]) {
              currentResponse = thisResponse.responses[questionIds[questionSectionIndex][questionIndex]];
            } else {
              currentResponse = {
                comments: "",
                values: "",
                selection: "",
                "auto-score": 0.00
              };
            }
            var backgroundSet = questionIndex % 2 == 0 ? cell_colors.question_odd : cell_colors.question_even;
            var backgroundColor = stuColor % 2 == 0 ? backgroundSet.odd : backgroundSet.even;
            var questionStyle = {
              border: cellBorder,
              fill: {
                patternType: "solid",
                fgColor: {
                  rgb: backgroundColor
                }
              }
            };
            col = currentResultsCol + (colCount + 1) + ((showComments ? 4 : 3) * questionIndex);
            var autoScore = currentResponse["auto-score"];
            autoScore = autoScore ? roundToTwo(autoScore) : "0.00";
            partScore += parseFloat(autoScore);
            var mergeCount = 0;
            // Response Column
            var otherResponse = otherTypeMessage(currentQuestion.questionType, currentResponse.selection, "RESPONSE");
            response.push(otherResponse);
            // Correctness Column
            if (showCorrectnessColumn(currentQuestion.questionType, "RESPONSE")) {
              response.push(currentResponse.values);
              responsePage.styles.push({
                row: responsePage.row,
                column: col + 1,
                style: questionStyle
              });
            } else {
              response.push("");
              mergeCount++;
            }
            // Score Column
            if (showScore(currentQuestion.questionType)) {
              response.push(autoScore);
              responsePage.styles.push({
                row: responsePage.row,
                column: col + 2,
                style: questionStyle
              });
            } else {
              response.push("");
              mergeCount++;
            }
            // Comment Column
            if (showComments) {
              response.push(currentResponse.comments);
              responsePage.styles.push({
                row: responsePage.row,
                column: col + 3,
                style: questionStyle
              });
            }
            if (mergeCount > 0) {
              responsePage.merges.push({
                s: {
                  r: responsePage.row,
                  c: col
                },
                e: {
                  r: responsePage.row,
                  c: col + mergeCount
                }
              });
            }
            responsePage.styles.push({
              row: responsePage.row,
              column: col,
              style: questionStyle
            });
          }
          response[4 - (assessmentData.anonymous ? 3 : 0)] = roundToTwo(partScore);
          if (oneLine) {
            if (!responsePage.sheet[responsePage.row]) {
              responsePage.sheet[responsePage.row] = [];
            }
            responsePage.sheet[responsePage.row] = responsePage.sheet[responsePage.row].concat(response);
          } else {
            responsePage.sheet.push(response);
          }

          responsePage.row++;
        }
        if (firstRow < lastRow) {
          responsePage.merges.push({
            s: {
              r: firstRow,
              c: 0
            },
            e: {
              r: lastRow,
              c: 0
            }
          });
          responsePage.merges.push({
            s: {
              r: firstRow,
              c: 1
            },
            e: {
              r: lastRow,
              c: 1
            }
          });
          responsePage.merges.push({
            s: {
              r: firstRow,
              c: 2
            },
            e: {
              r: lastRow,
              c: 2
            }
          });
        }
      }
      if (oneLine) {
        currentResultsCol = col + colCount - (showComments ? 0 : 1);
      }
      // [sectionSeparator] rows of seperation after section's responses block
      if (!oneLine) {
        for (i = 0; i < sectionSeparator; i++) {
          responsePage.sheet.push([]);
          responsePage.row++;
        }
      }
    } else {
      delete exportPages.responsePage;
    }

    ////
    // Question Details Sheet
    ////
    questionPage = exportPages["questionPage"];
    if ($("#questionDetails").prop("checked")) {
      // Generate question sections
      //
      // Loop through questions in section, add the questions section
      var questionItems = ["questionNum", "hash", "questionTypeString", "instruction"];
      var questionLabels = {
        questionNum: samigoStrings.export_question_num,
        questionTypeString: samigoStrings.export_question_type,
        hash: samigoStrings.export_question_corr,
        instruction: samigoStrings.export_question_inst
      }
      var sectionRows = 0;
      for (currentItem of questionItems) {
        var colColor = 0;
        var questionRow = [];
        var colCounter = 0;
        if (!(currentItem == "hash" && !$("#includeCorr").prop("checked"))) {
          for (questionIndex = 0; questionIndex < questionIds[questionSectionIndex].length; questionIndex++) {
            var cellStyle = colColor % 2 == 0 ? cell_colors.question_even : cell_colors.question_odd;
            var backgroundColor = cellStyle.background;
            var headFont = cellStyle.headFont;
            var subFont = cellStyle.subFont;
            var questionColor = sectionRows % 2 == 0 ? cellStyle.even : cellStyle.odd;
            colColor++;

            var headStyle = {
              border: cellBorder,
              font: headFont,
              isHead: true,
              headScope: "colgroup",
              fill: {
                patternType: "solid",
                fgColor: {
                  rgb: backgroundColor
                }
              }
            };

            var subStyle = {
              border: cellBorder,
              isHead: true,
              headScope: "row",
              fill: {
                patternType: "solid",
                fgColor: {
                  rgb: sectionRows % 2 == 0 ? cell_colors.student_even : cell_colors.student_odd
                }
              }
            };

            var questionStyle = {
              font: sectionRows == 0 ? headFont : null,
              border: cellBorder,
              isHead: sectionRows == 0 ? true : false,
              headScope: "col",
              fill: {
                patternType: "solid",
                fgColor: {
                  rgb: sectionRows == 0 ? backgroundColor : questionColor
                }
              }
            };

            var currentQuestion = questions[questionIds[questionSectionIndex][questionIndex]];
            if (questionIndex == 0) {
              if (sectionRows == 0) {
                questionRow.push(sectionTitles[questionSectionIndex] + " " + samigoStrings.export_question_detail);
                questionPage.styles.push({
                  row: questionPage.row,
                  column: colCounter,
                  style: headStyle
                });
              } else {
                questionRow.push("" + questionLabels[currentItem]);
                questionPage.styles.push({
                  row: questionPage.row,
                  column: colCounter,
                  style: subStyle
                });
              }
              colCounter++;
            }
            questionRow.push("" + ("" + stripHTML(currentQuestion[currentItem])));
            questionRow.push("");
            questionRow.push("");
            questionPage.merges.push({
              s: {
                r: questionPage.row,
                c: colCounter
              },
              e: {
                r: questionPage.row,
                c: colCounter + 2
              }
            });
            questionPage.styles.push({
              row: questionPage.row,
              column: colCounter,
              style: questionStyle
            });
            colCounter += 3;
          }
          questionPage.sheet.push(questionRow);
          questionPage.row++;
        }
        sectionRows++;
      }


      questionRows = [];
      questionColumnNum = 0;
      maxRow = 0;
      maxCol = 0;
      colColor = 0;
      for (questionIndex = 0; questionIndex < questionIds[questionSectionIndex].length; questionIndex++) {
        var cellStyle = colColor % 2 == 0 ? cell_colors.question_even : cell_colors.question_odd;
        var backgroundColor = sectionRows % 2 == 0 ? cellStyle.even : cellStyle.odd;
        var questionStyle = {
          border: cellBorder,
          fill: {
            patternType: "solid",
            fgColor: {
              rgb: backgroundColor
            }
          }
        };
        var currentQuestion = questions[questionIds[questionSectionIndex][questionIndex]];
        var questionRowNum = 0;
        var fieldNum = 1;

        colColor++;
        for (thisAnswer of currentQuestion.answers.sort(function (a, b) {
          return b.id - a.id
        })) {
          if (!questionRows[questionRowNum]) {
            questionRows[questionRowNum] = [];
          }
          if (questionColumnNum == 0) {
            questionRows[questionRowNum][questionColumnNum] = "";
            questionColumnNum++;
          }
          if (showOptionRow(currentQuestion.questionType)) {
            questionRows[questionRowNum][questionColumnNum] = samigoStrings.export_option + " " + fieldNum + ": " + stripHTML(thisAnswer.questionText);
            questionPage.styles.push({
              row: questionPage.row + questionRowNum,
              column: questionColumnNum,
              style: questionStyle
            });
            questionRows[questionRowNum][questionColumnNum + 1] = "";
            questionRows[questionRowNum][questionColumnNum + 2] = "";
            var thisMerge = {
              s: {
                r: questionPage.row + questionRowNum,
                c: questionColumnNum
              },
              e: {
                r: questionPage.row + questionRowNum,
                c: questionColumnNum + 2
              }
            };
            questionPage.merges.push(thisMerge);
            questionRowNum++;
          }
          fieldNum++;
          if (!questionRows[questionRowNum]) {
            questionRows[questionRowNum] = [];
          }
          var cols = 0;
          if (showLabelColumn(currentQuestion.questionType)) {
            questionRows[questionRowNum][questionColumnNum] = "" + samigoStrings.export_label;
            questionPage.styles.push({
              row: questionPage.row + questionRowNum,
              column: questionColumnNum,
              style: questionStyle
            });
            cols++;
          }
          if (showTextColumn(currentQuestion.questionType)) {
            questionRows[questionRowNum][questionColumnNum + cols] = "" + questionTextColumnName[currentQuestion.questionType];
            questionPage.styles.push({
              row: questionPage.row + questionRowNum,
              column: questionColumnNum + cols,
              style: questionStyle
            });
            cols++;
          }
          if (showCorrectnessColumn(currentQuestion.questionType, "QUESTION")) {
            questionRows[questionRowNum][questionColumnNum + cols] = "" + samigoStrings.export_correctness;
            questionPage.styles.push({
              row: questionPage.row + questionRowNum,
              column: questionColumnNum + cols,
              style: questionStyle
            });
            cols++
          }

          if (cols < 3 && cols > 0) {
            var span = 3 - cols;
            var thisMerge = {
              s: {
                r: questionPage.row + questionRowNum,
                c: questionColumnNum + (cols - 1)
              },
              e: {
                r: questionPage.row + questionRowNum,
                c: questionColumnNum + (cols - 1) + span
              }
            };
            questionPage.merges.push(thisMerge);
          }

          questionRowNum++;
          for (thisText of thisAnswer.answerTexts) {
            if (!questionRows[questionRowNum]) {
              questionRows[questionRowNum] = [];
            }
            var cols = 0;
            if (showLabelColumn(currentQuestion.questionType)) {
              questionRows[questionRowNum][questionColumnNum] = "" + thisText.label;
              questionPage.styles.push({
                row: questionPage.row + questionRowNum,
                column: questionColumnNum,
                style: questionStyle
              });
              cols++;
            }
            if (showTextColumn(currentQuestion.questionType)) {
              questionRows[questionRowNum][questionColumnNum + cols] = "" + stripHTML(otherTypeMessage(currentQuestion.questionType, thisText.text, "QUESTION"));
              questionPage.styles.push({
                row: questionPage.row + questionRowNum,
                column: questionColumnNum + cols,
                style: questionStyle
              });
              cols++;
            }
            if (showCorrectnessColumn(currentQuestion.questionType, "QUESTION")) {
              questionRows[questionRowNum][questionColumnNum + cols] = "" + thisText["is-correct"];
              questionPage.styles.push({
                row: questionPage.row + questionRowNum,
                column: questionColumnNum + cols,
                style: questionStyle
              });
              cols++;
            }
            maxRow = maxRow < questionRowNum ? questionRowNum : maxRow;
            if (cols < 3 && cols > 0) {
              var span = 3 - cols;
              var thisMerge = {
                s: {
                  r: questionPage.row + questionRowNum,
                  c: questionColumnNum + (cols - 1)
                },
                e: {
                  r: questionPage.row + questionRowNum,
                  c: questionColumnNum + (cols - 1) + span
                }
              };
              questionPage.merges.push(thisMerge);
            }
            questionRowNum++;
          }
          if (currentQuestion.questionType == CALCULATED_QUESTION) break;
        }
        max = maxCol < questionColumnNum ? questionColumnNum : maxCol;
        questionColumnNum++;
        questionColumnNum++;
        questionColumnNum++;
      }

      for (x = 0; x < maxRow; x++) {
        for (y = 0; y < maxCol; y++) {
          if (!questionRows[x][y]) {
            questionRows[x][y] = "";
          }
        }
      }

      for (questionRow of questionRows) {
        questionPage.sheet.push(questionRow);
        questionPage.row++;
      }
      // [sectionSeparator] rows of seperation after section's question block
      for (i = 0; i < sectionSeparator; i++) {
        questionPage.sheet.push([]);
        questionPage.row++;
      }
    } else {
      delete exportPages.questionPage;
    }

  }

  var longestRow = 0;
  for (exportPageKey of Object.keys(exportPages)) {
    exportSheet = exportPages[exportPageKey].sheet;
    exportMerges = exportPages[exportPageKey].merges;
    for (row of exportSheet) {
      if (row.length > longestRow) {
        longestRow = row.length;
      }
    }

    for (rowIndex = 0; rowIndex < exportSheet.length; rowIndex++) {
      while (exportSheet[rowIndex].length <= longestRow) {
        exportSheet[rowIndex].push("");
      }
    }

    for (row = 0; row < exportSheet.length; row++) {
      for (column = 0; column < exportSheet[row].length; column++) {
        if (!exportSheet[row][column]) exportSheet[row][column] = "";
      }
    }
  }

  prepareFileAndPreview();
}

function fitToColumn(arrayOfArray) {
  // get maximum character of each column
  return arrayOfArray[0].map((a, i) => ({
    wch: Math.max(...arrayOfArray.map(a2 => (a2[i].toString().length)))
  }));
}

var workBook = {};
function prepareFileAndPreview() {
  workBook = new WorkBook();
  $("#tab_holder").html('<div id="tabs"></div>');
  $("#tabs").append('<ul id="preview_tab_items"></ul>');
  for (exportPageKey of Object.keys(exportPages)) {
    exportSheet = exportPages[exportPageKey].sheet;
    var ws = aoa_to_sheet(exportSheet);
    for (style of exportPages[exportPageKey].styles) {
      cell_name = XLSX.utils.encode_cell(({
        c: style.column,
        r: style.row
      }));
      ws[cell_name].s = style.style;
      ws[cell_name].s.alignment = {
        vertical: "top",
        wrapText: true
      };
    }
    if (!ws['!merges']) ws['!merges'] = [];
    for (merge of exportPages[exportPageKey].merges) {
      ws['!merges'].push(merge);
    }

    //		ws['!cols'] = fitToColumn(exportSheet);

    var range = XLSX.utils.decode_range(ws['!ref']);
    var noRows = range.e.r;
    var noCols = range.e.c;
    var wsrows = [];
    for (i = 0; i < noRows; i++) {
      wsrows.push({
        hpt: 22
      });
    }
    ws['!rows'] = wsrows;
    var ws_name = exportPageKey;
    var ws_title = exportPages[exportPageKey].title;
    book_append_sheet(workBook, ws, ws_title);
    $("#preview_tab_items").append('<li><a href="#preview_' + ws_name + '_t">' + ws_title + '</a></li>');
    $("#tabs").append('<div id="preview_' + ws_name + '_t" style="width: 100%; overflow: auto; display: none;">'
      + '<div id="preview_' + ws_name + '" class="tabs_content" style="display: none; padding: 0"></div></div>');
    $('#preview_' + exportPageKey).html(sheet_to_html(ws));
  }
  $("#tabs").tabs({
    heightStyle: "fill",
    create: function (event, ui) {
      //executed after tab is created.
      $('.tabs_content').show();
    },
    activate: function (event, ui) {
      tabSel = $(event.srcElement).attr("href");
      if (tabSel) {
        currentTab = tabSel;
      }
    },
    active: 0
  });
  if (currentTab) $("a[href$='" + currentTab + "']").click();
}

function exportFile() {
  var filename = assessmentData.title.replace(/[^a-z0-9]/gi, '_').toLowerCase() + "-" + Date.now().toString() + ".xlsx";
  var defaultCellStyle = {
    font: {
      name: "Verdana",
      sz: 11,
      color: "FF00FF88"
    }
  };
  var wopts = {
    bookType: 'xlsx',
    bookSST: true,
    type: 'binary',
    defaultCellStyle: defaultCellStyle,
    showGridLines: true
  };
  var wbout = XLSX.write(workBook, wopts);
  saveAs(new Blob([s2ab(wbout)], {
    type: ""
  }), filename)
}

var answerItems = {};
var textSequence = {};
var answerSequence = {};
var maxItems = 0;

function loadQuestions(data) {
  // Loop through the section of the assessment and build local objects for sectionTitles, questionIds, and questions
  // Sorting sections, questions, and answers by sequence
  var thisSections = data.sections.sort(function (a, b) {
    return a.sequence - b.sequence
  });
  for (sectionIndex = 0; sectionIndex < thisSections.length; sectionIndex++) {
    var sectionDescription = thisSections[sectionIndex].description.length > 0 ? " (" + $.trim(stripHTML(thisSections[sectionIndex].description)) + ")" : "";
    sectionTitles[sectionIndex] = [samigoStrings.export_section + " " + thisSections[sectionIndex].sequence.toString() + sectionDescription];
    questionIds[sectionIndex] = [];
    var thisQuestions = thisSections[sectionIndex].questions.sort(function (a, b) {
      return a.sequence - b.sequence
    });
    // Loop through questions
    for (questionIndex = 0; questionIndex < thisQuestions.length; questionIndex++) {
      var question = thisQuestions[questionIndex];

      if (question.type == FILL_IN_BLANK || question.type == FILL_IN_NUMERIC) {
        var markers = question.metadata["MARKERS_PAIR"];
        if (!markers) markers = "{}";
        markers = markers.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
        var markersReg = new RegExp(markers, "g");
        question.instruction = question.instruction.replace(markersReg, "_____");
      }

      question.instruction = decodeHTML(question.instruction);

      var answers = [];
      questionAnalysis[question.id] = {};
      questionAnalysis[question.id].label = "P" + (sectionIndex + 1) + "-Q" + (questionIndex + 1);
      questionAnalysis[question.id].instruction = question.instruction;
      questionAnalysis[question.id].correct = 0;
      questionAnalysis[question.id].incorrect = 0;
      questionAnalysis[question.id].responses = [];
      questionAnalysis[question.id].wholeGroup = 0;
      questionAnalysis[question.id].upper = [];
      questionAnalysis[question.id].lower = [];
      questionAnalysis[question.id].upperPercent = 0;
      questionAnalysis[question.id].lowerPercent = 0;
      questionAnalysis[question.id].discrim = 0;
      questionAnalysis[question.id].frequency = {
        values: [0],
        correct: []
      };
      questionAnalysis[question.id].studentsWithAllCorrect = [];
      questionIds[sectionIndex][questionIndex] = question.id;
      // Loop through texts
      var questionTexts = question.texts.sort(function (a, b) {
        return a.sequence - b.sequence
      });
      var itemCount = 0;
      for (textIndex = 0; textIndex < question.texts.length; textIndex++) {
        if (!analyzeItemLevel(question.type)) {
          questionAnalysis[question.id].frequency.values[itemCount + 1] = 0;
          itemCount++;
        }
        var thisAnswers = questionTexts[textIndex].answers.sort(function (a, b) {
          return a.sequence - b.sequence
        });
        // Loop through answer texts
        var answerTexts = [];
        var correctAnswers = 0;
        for (answerIndex = 0; answerIndex < thisAnswers.length; answerIndex++) {
          var thisAnswer = thisAnswers[answerIndex];
          if(showLabelColumn(question.type) && !thisAnswer.text) {
            continue;
          }
          var correctness = thisAnswer["is-correct"] == true ? samigoStrings.export_correct : samigoStrings.export_incorrect;
          if (analyzeItemLevel(question.type)) {
            questionAnalysis[question.id].frequency.values[itemCount + 1] = 0;
            if (thisAnswer["is-correct"] == true && highlightCorrect(question.type)) questionAnalysis[question.id].frequency.correct[itemCount + 1] = 1;
            itemCount++;
          }
          if (thisAnswer["is-correct"] == true) correctAnswers++;
          // Answer labels for calculated questions use A, B, C, etc instead of
          // the variable name which is what we actually want
          var label = (question.type === CALCULATED_QUESTION && answerIndex in questionTexts) ? questionTexts[answerIndex].text : thisAnswer.label;
          answerTexts.push({
            label: label,
            text: decodeHTML(thisAnswer.text),
            "is-correct": correctness
          });
          answerItems[thisAnswer.id] = {
            label: label,
            text: decodeHTML(stripHTML(thisAnswer.text)),
            freq: (itemCount)
          };
          var thisSequence = 0;
          var thisTextId = 0;
          var thisSequenceText = questionTexts[textIndex];
          if (thisSequenceText) {
            thisSequence = questionTexts[textIndex].sequence;
            thisTextId = questionTexts[textIndex].id;
          }
          textSequence[thisTextId] = thisSequence;
          answerSequence[thisAnswer.id] = thisAnswer.sequence;
        }
        answers.push({
          questionText: decodeHTML(questionTexts[textIndex].text),
          answerTexts: answerTexts
        });
      }
      maxItems = maxItems < itemCount ? itemCount : maxItems;


      var questionValues = {
        questionTypeString: questionTypes[question.type],
        questionType: question.type,
        instruction: question.instruction,
        hash: question["question-hash"],
        questionNum: samigoStrings.export_section + ": " + (sectionIndex + 1) + ", " + samigoStrings.question + ": " + (questionIndex + 1),
        answers: answers,
        correctAnswers: correctAnswers
      };
      questions[question.id] = questionValues;
    }
  }
}

var assessmentData = {};

function loadAssessment(data) {
  assessmentData = data;
}

function loadResponses(data) {
  // Loop through students
  var numSubmissions = 0;
  assessmentData["anonymous"] = data.anonymous;
  var sortedresponses = data.students.sort(function (a, b) {
    var cmp1 = a.student["last-name"].localeCompare(b.student["last-name"]);
    if (cmp1 == 0) {
      return a.student["first-name"].localeCompare(b.student["first-name"]);
    } else {
      return cmp1;
    }
  });
  data.students = sortedresponses;
  for (studentIndex = 0; studentIndex < data.students.length; studentIndex++) {
    var thisStudent = data.students[studentIndex];
    if (!data.anonymous) {
      responses[thisStudent.student["user-name"]] = [];
      students[thisStudent.student["user-name"]] = thisStudent.student;
    }
    // Loop through student's assessment responses
    for (studentResponseIndex = 0; studentResponseIndex < thisStudent["student-response"].length; studentResponseIndex++) {
      numSubmissions++;
      var studentResponse = {};
      var thisStudentResponse = thisStudent["student-response"][studentResponseIndex];
      var stuIdentifier = assessmentData.anonymous ? thisStudentResponse.id.toString() : thisStudent.student["user-name"];
      // Create the student's array when needed
      if (responses[stuIdentifier] == null) {
        responses[stuIdentifier] = [];
      }
      if (thisStudentResponse.responses != null) {
        studentResponse.comment = stripHTML(thisStudentResponse["assessment-grading-comments"]);
        studentResponse["final-score"] = thisStudentResponse["final-score"] ? thisStudentResponse["final-score"] : 0;
        studentResponse.id = thisStudentResponse.id.toString();
        studentResponse["time-start"] = thisStudentResponse["attemp-date"] ? new Date(thisStudentResponse["attemp-date"]).toLocaleString() : "-";
        studentResponse["time-end"] = thisStudentResponse["submit-date"] ? new Date(thisStudentResponse["submit-date"]).toLocaleString() : "-";
        studentResponse["submission-order"] = thisStudentResponse["submission-order"];
        if (thisStudentResponse["submit-date"] && thisStudentResponse["submit-date"]) {
          var timeTaken = getTimeTaken(thisStudentResponse["submit-date"] - thisStudentResponse["attemp-date"]);
          studentResponse["time-taken"] = "" + timeTaken.hour + ":" + timeTaken.minute + ":" + timeTaken.seconds;
        } else {
          studentResponse["time-taken"] = "-";
        }
        studentResponse.responses = {};
        // Loop through question responses
        var correctAnswers = 0;
        for (responseIndex = 0; responseIndex < thisStudentResponse.responses.length; responseIndex++) {
          var responseValues = "";
          var selectionValues = "";
          var gradingComments = "";
          var thisStudentReaponseAnswer = thisStudentResponse.responses[responseIndex];
          var multiField = thisStudentReaponseAnswer["response-items"].length > 1 ? true : false;
          var responseItems = {};
          // Calculated question responses get sorted on answer ID, all other responses are sorted
          // on item ID, see QuestionScoreListener.questionScores() for more details.
          if (CALCULATED_QUESTION === questions[thisStudentReaponseAnswer["response-items"][0]["pub-item-id"]].questionType) {
            responseItems = thisStudentReaponseAnswer["response-items"].sort(function (a, b) {
              return a.id - b.id;
            });
          } else {
            responseItems = thisStudentReaponseAnswer["response-items"].sort(function (a, b) {
              if (a["question-text-id"] == b["question-text-id"]) {
                return answerSequence[a.id] - answerSequence[b.id];
              } else {
                return textSequence[a["question-text-id"]] - textSequence[b["question-text-id"]]
              }
            });
          }
          thisStudentReaponseAnswer.agentId = stuIdentifier;
          thisStudentReaponseAnswer["final-score"] = studentResponse["final-score"];
          questionAnalysis[thisStudentReaponseAnswer.id].responses.push(thisStudentReaponseAnswer);
          // Loop through field responses
          var allItemsCorrect = true;
          for (responseItemIndex = 0; responseItemIndex < responseItems.length; responseItemIndex++) {
            var questionType = questions[responseItems[responseItemIndex]["pub-item-id"]].questionType;
            if (questionType == MULTIPLE_CORRECT && questions[responseItems[responseItemIndex]["pub-item-id"]].correctAnswers != responseItems.length) allItemsCorrect = false;
            if (multiField) responseValues += selectionText(questionType) + " " + (responseItemIndex + 1) + ": ";
            if (!responseItems[responseItemIndex]["is-correct"] == true) allItemsCorrect = false;
            var correctness = responseItems[responseItemIndex]["is-correct"] == true ? samigoStrings.export_correct : samigoStrings.export_incorrect;
            responseValues += correctness;
            if (multiField) responseValues += "\n";
            var responseId = responseItems[responseItemIndex].id;
            if (responseId && (responseId > -1 || responseId.startsWith("D"))) {
              var responseText = useMainText(questionType) ? decodeHTML(responseItems[responseItemIndex]["main-text"]) : decodeHTML(answerItems[responseId].text);
              if (multiField) selectionValues += selectionText(questionType) + " " + (responseItemIndex + 1) + ": ";
              if (responseItems[responseItemIndex]["is-correct"] == true) {
                questionAnalysis[thisStudentReaponseAnswer.id].frequency.values[answerItems[responseId].freq]++;
              } else if (analyzeItemLevel(questionType) && highlightCorrect(questionType)) {
                questionAnalysis[thisStudentReaponseAnswer.id].frequency.values[answerItems[responseId].freq]++;
              }
              // Only for multiple choice types
              if (answerItems[responseId].label && showLabelColumn(questionType)) {
                if(responseItems[responseItemIndex]["selected"] === false) {
                  responseText = samigoStrings.export_not_selected;
                }
                selectionValues += answerItems[responseId].label + " - " +
                  responseText;
              } else {
                selectionValues += responseText;
              }
              if (multiField) selectionValues += "\n";
            } else {
              if (multiField) {
                var thisSelectionText = responseItems[responseItemIndex]["main-text"] ? decodeHTML(responseItems[responseItemIndex]["main-text"]) + "\n" : samigoStrings.no_answer + "\n";
                selectionValues += selectionText(questionType) + " " + (responseItemIndex + 1) + ": " + thisSelectionText;
              } else {
                selectionValues = responseItems[responseItemIndex]["main-text"] ? decodeHTML(responseItems[responseItemIndex]["main-text"]) : samigoStrings.no_answer;
              }
            }
            gradingComments = decodeHTML(stripHTML(responseItems[responseItemIndex]["grading-comments"]));
          }
          if (allItemsCorrect) {
            questionAnalysis[thisStudentReaponseAnswer.id].correct++;
            questionAnalysis[thisStudentReaponseAnswer.id].studentsWithAllCorrect.push(stuIdentifier);
            if (analyzeItem(questionType)) correctAnswers++;
          } else {
            questionAnalysis[thisStudentReaponseAnswer.id].incorrect++;
          }
          studentResponse.responses[thisStudentReaponseAnswer.id] = {
            selection: stripHTML(selectionValues),
            values: responseValues,
            "auto-score": thisStudentReaponseAnswer["auto-score"],
            comments: gradingComments
          };
        }
        studentResponse["num-correct"] = correctAnswers;
        responses[stuIdentifier].push(studentResponse);
        students[stuIdentifier] = thisStudent.student;
      }
    }
  }
  var percent27 = Math.round(numSubmissions * 27 / 100);
  for (question of Object.keys(questionAnalysis)) {
    if (!questionAnalysis[question].responses) continue;
    var responsesCount = questionAnalysis[question].responses.length
    questionAnalysis[question].wholeGroup = Math.trunc((questionAnalysis[question].correct / responsesCount) * 100);
    if (responsesCount != 0) {
      var filteredGradings = questionAnalysis[question].responses.sort(sortByScoreAndUniqueIdentifier);
      var filteredGradingsSize = filteredGradings.length;
      if (percent27 == 0) percent27 = 1;

      for (i = 0; i < percent27; i++) {
        questionAnalysis[question].lower.push(filteredGradings[i].agentId);
        questionAnalysis[question].upper.push(filteredGradings[(filteredGradingsSize - 1) - i].agentId);
      }

      var numStudentsWithAllCorrectFromUpperQuartile = 0;
      var numStudentsWithAllCorrectFromLowerQuartile = 0;

      for (agentId of questionAnalysis[question].studentsWithAllCorrect) {
        if (questionAnalysis[question].upper.includes(agentId)) {
          numStudentsWithAllCorrectFromUpperQuartile++;
        }
        if (questionAnalysis[question].lower.includes(agentId)) {
          numStudentsWithAllCorrectFromLowerQuartile++;
        }
      }

      questionAnalysis[question].discrim = roundToTwoF((numStudentsWithAllCorrectFromUpperQuartile - numStudentsWithAllCorrectFromLowerQuartile) / percent27);

      var percentCorrectFromUpperQuartileStudents = numStudentsWithAllCorrectFromUpperQuartile / percent27 * 100;

      var percentCorrectFromLowerQuartileStudents = numStudentsWithAllCorrectFromLowerQuartile / percent27 * 100;

      questionAnalysis[question].upperPercent = Math.trunc(percentCorrectFromUpperQuartileStudents);
      questionAnalysis[question].lowerPercent = Math.trunc(percentCorrectFromLowerQuartileStudents);

    }
  }

}

$.urlParam = function (name) {
  var results = new RegExp('[\?&]' + name + '=([^&#]*)').exec(window.location.href);
  return results[1] || 0;
}

function beginLoading() {
  $("#export_error").remove();
  var statusBlock = '<div id="throbber" style="width: 100%;padding-top: 40px;text-align: center;background-color: #eee;padding-bottom: 40px;"><img src="/samigo-app/images/ajaxReq.gif"><br><span id="loading_task">Loading Some Stuff</span></div>';
  $("#tab_holder").prepend(statusBlock);
  $("#tabs").hide();
}

function loadingMessage(message) {
  $("#loading_task").text(message);
}

function endLoading() {
  $("#throbber").remove();
  $("#tabs").show();
  $("button.export").prop("disabled", false);
}

function endLoadingError() {
  $("#export_error").remove();
  $("#throbber").remove();
  var errorMsg = 'There was an error while creating the formatted export preview, please try refreshing the page.  If errors persist please email collab-support@virginia.edu';
  $("#tab_holder").prepend('<div id="export_error" style="width: 100%;padding-top: 40px;text-align: center;background-color: #eee;padding-bottom: 40px;"><h3>' + errorMsg + '</h3></div>');
  $("button.export").prop("disabled", true);
}

$(document).ready(function () {
  var assessmentId = $('#editTotalResults\\:publishedId').val();
  var classicButton = $('#editTotalResults\\:exportButton');
  classicButton.attr("aria-labelledby", "classicExport");
  beginLoading();
  loadingMessage("Loading Assessment Data");
  $.ajax({
    dataType: "json",
    url: '/api/samigo/assessment/' + assessmentId,
    success: function (data) {
      loadAssessment(data);
      // Load the assessment questions from the API
      loadingMessage("Loading Question Data");
      $.ajax({
        dataType: "json",
        url: '/api/samigo/assessment/' + assessmentId + '/questions',
        success: function (data) {
          loadQuestions(data);
          // Load the assessment responses from the API
          loadingMessage("Loading Responses Data");
          $.ajax({
            dataType: "json",
            url: '/api/samigo/assessment/' + assessmentId + '/responses',
            success: function (data) {
              loadResponses(data);
              buildExport();
              endLoading();
            },
            error:  function () {
              endLoadingError();
            }
          });
        },
        error:  function () {
          endLoadingError();
        }
      });
    },
    error: function () {
      endLoadingError();
    }
  });
});
