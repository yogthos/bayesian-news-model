"""Print sheets, shapes and first rows of a spreadsheet/CSV. Usage: python -I peek.py FILE [nrows]"""
import sys, pandas as pd
p = sys.argv[1]; n = int(sys.argv[2]) if len(sys.argv) > 2 else 4
pd.set_option("display.width", 250); pd.set_option("display.max_columns", 40)
if p.endswith(".csv"):
    d = pd.read_csv(p, nrows=200, encoding="latin-1"); print(list(d.columns)); print(d.head(n))
else:
    x = pd.ExcelFile(p)
    for s in x.sheet_names:
        d = x.parse(s, header=None, nrows=200)
        print("== sheet", s, d.shape); print(d.head(n).to_string()[:2500])
