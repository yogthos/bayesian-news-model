# Tidy tables of the V-Dem editions held under data/raw/vintages/vdem/<version>/
# (bnm-7yg.8.3.6, docs/AVAILABILITY.md), for bnm.known/read-vintages:
#
#   data/raw/vintages/vdem/<version>/tidy.tsv   iso3 year vdem_polyarchy ...
#
# The variables the year row reads (bnm.political-gauges/year-row), named as
# scripts/political-long.py names them in data/derived/political-annual.csv;
# a variable an edition lacks is left blank.
#
#   Rscript --vanilla scripts/vdem-editions.R data/raw/vintages/vdem

args <- commandArgs(trailingOnly = TRUE)
base <- args[1]
vars <- c(polyarchy = "v2x_polyarchy", clphy = "v2x_clphy", csreprss = "v2csreprss",
          cspart = "v2x_cspart", ex_military = "v2x_ex_military", neopat = "v2x_neopat",
          xpe_exlsocgr = "v2xpe_exlsocgr", xpe_exlecon = "v2xpe_exlecon", rule = "v2x_rule",
          caassemb = "v2caassemb")
for (v in list.dirs(base, recursive = FALSE)) {
  f <- file.path(v, "vdem.RData")
  if (!file.exists(f)) next
  env <- new.env()
  nm <- load(f, envir = env)
  d <- get(nm[1], envir = env)
  out <- data.frame(iso3 = d$country_text_id, year = d$year)
  for (k in names(vars)) {
    col <- vars[[k]]
    out[[paste0("vdem_", k)]] <- if (col %in% names(d)) d[[col]] else NA
  }
  write.table(out, file.path(v, "tidy.tsv"), sep = "\t", quote = FALSE, row.names = FALSE, na = "")
  cat(basename(v), nrow(out), "rows,", sum(vars %in% names(d)), "of", length(vars), "variables\n", file = stderr())
}
