(ns bnm.xlsx-test
  (:require [bnm.xlsx :as x]
            [clojure.test :refer [deftest is]]))

(deftest shared-strings-join-their-runs
  (is (= ["Total Index" "Energy" "a&b"]
         (x/shared-strings "<sst><si><t>Total Index</t></si><si><r><t>Ene</t></r><r><t xml:space=\"preserve\">rgy</t></r></si><si><t>a&amp;b</t></si></sst>"))))

(deftest sheet-rows-by-column
  (is (= [[nil "Total Index" "Energy"] ["1960M01" "21.1"] [nil nil nil "x"]]
         (x/sheet-rows (str "<worksheet><sheetData>"
                            "<row r=\"1\"><c r=\"A1\" s=\"6\"/><c r=\"B1\" t=\"s\"><v>0</v></c><c r=\"C1\" t=\"s\"><v>1</v></c></row>"
                            "<row r=\"2\"><c r=\"A2\" t=\"inlineStr\"><is><t>1960M01</t></is></c><c r=\"B2\"><v>21.1</v></c></row>"
                            "<row r=\"4\"><c r=\"D4\" t=\"str\"><v>x</v></c></row>"
                            "</sheetData></worksheet>")
                       ["Total Index" "Energy"]))))

(deftest column-letters
  (is (= [0 1 25 26 80] (map x/column-index ["A" "B" "Z" "AA" "CC"]))))
