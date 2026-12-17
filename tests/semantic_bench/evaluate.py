#!/usr/bin/env python3
"""Score offline model results from JSONL {id, output, latency_ms}.

No web/API calls. Cases are synthetic. Exact reference match is strict; normalized
word edit rates are indicative, not proof of semantic accuracy. Inspect failures.
"""
import argparse
import json
import re
import statistics
import unicodedata
from pathlib import Path

def tokens(s):
    plain="".join(c for c in unicodedata.normalize("NFKD",s) if unicodedata.category(c)!="Mn")
    return re.findall(r"\w+",plain.lower())

def distance(a,b):
    prev=list(range(len(b)+1))
    for i,x in enumerate(a,1):
        cur=[i]
        for j,y in enumerate(b,1):
            cur.append(min(prev[j]+1,cur[-1]+1,prev[j-1]+(x!=y)))
        prev=cur
    return prev[-1]

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("results",type=Path)
    ap.add_argument("--cases",type=Path,default=Path(__file__).with_name("cases.json"))
    args=ap.parse_args()
    cases=json.loads(args.cases.read_text())
    results={}
    for line in args.results.read_text().splitlines():
        if not line.strip():continue
        record=json.loads(line)
        if record["id"] in results:raise ValueError("Duplicate case: "+record["id"])
        results[record["id"]]=record
    exact=0;errors=0;word_total=0;latencies=[];missing=0;preservation_errors=0
    for case in cases:
        record=results.get(case["id"])
        if record is None:
            print("MISSING",case["id"]);missing+=1;continue
        out=record.get("output") or ""
        expected=case["expected"]
        matched=out.strip() in expected
        exact+=matched
        score,n=min((distance(tokens(ref),tokens(out)),len(tokens(ref))) for ref in expected)
        errors+=score;word_total+=n
        if case["category"]=="preserve" and tokens(out)!=tokens(case["input"]):preservation_errors+=1
        if isinstance(record.get("latency_ms"),(int,float)):latencies.append(record["latency_ms"])
        print("PASS" if matched else "REVIEW",case["id"],"word_edits",score,"output",json.dumps(out,ensure_ascii=False))
    print(f"Exact {exact}/{len(cases)}; missing {missing}; word edit rate {errors/max(1,word_total):.3f}; preservation errors {preservation_errors}")
    if latencies:print("Median latency ms:",statistics.median(latencies))
    if missing:raise SystemExit(2)

if __name__=="__main__":main()
