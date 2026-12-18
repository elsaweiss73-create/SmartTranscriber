#!/usr/bin/env python3
"""Continuation of the Dec 18 experiment after Gemma 31B returned 429.
Consumes no more than 46 additional requests: 23 NVIDIA, 23 Gemma 26B.
An earlier failed Gemma 31B request and successful NVIDIA probe count toward
48 total attempts. No retry, no switching to a paid endpoint.
"""
import collections,json,os,pathlib,re,statistics,sys,time,urllib.error
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[2]/"openrouter_bench"))
import run
NVIDIA='nvidia/nemotron-3.5-lightning:free'
GEMMA='google/gemma-4-26b-a4b-it:free'
MODELS=(NVIDIA,GEMMA)
# Limit the original helper's allowed models specifically for this continuation.
run.MODELS=MODELS
def error_summary(e):
    try:
        body=json.loads(e.read(100_000)); er=body.get('error',{}); meta=er.get('metadata',{}) or {}
        message=re.sub(r'sk-or-[A-Za-z0-9-]+','[redacted]',str(er.get('message','')))
        message=re.sub(r'[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}','[redacted]',message,flags=re.I)
        raw=str(meta.get('raw',''))
        cat=next((k for k in ('daily','rate limit','quota','temporarily','upstream','provider','capacity','credits','billing','authentication','unauthorized') if k in (message+' '+raw).lower()),'unspecified')
        return {'status':e.code,'category':cat,'message':message[:250],'provider':meta.get('provider_name'),'retry_after':e.headers.get('Retry-After')}
    except Exception:return {'status':e.code,'category':'unclassified'}
def main():
    root=pathlib.Path(sys.argv[1])
    cases=run.load_cases()
    probe=json.loads((root/'alternate-probe.json').read_text())
    if len(cases)!=24 or probe.get('requested_model')!=NVIDIA or probe.get('cost')!=0 or probe.get('id')!=cases[0]['id'] or 'output' not in probe:raise ValueError('Prior probe not verified')
    prior=json.loads((root/'summary.json').read_text())
    if prior['attempts']!=1:raise ValueError('Prior attempt count mismatch')
    key=os.environ.get('OPENROUTER_API_KEY')
    if not key:raise ValueError('No API key')
    cat=run.request('/models')
    enabled=set(); failures={}
    for mid in MODELS:
        # Check each candidate without aborting the other if the free endpoint disappeared.
        run.MODELS=(mid,)
        try:run.check_catalog(cat);enabled.add(mid)
        except ValueError:failures[mid]={'reason':'no current verified free catalog endpoint'}
    run.MODELS=MODELS
    if not enabled:raise ValueError('No verified free endpoints')
    rows=[probe];attempts=0; planned={NVIDIA:24,GEMMA:23}
    path=root/'continuation-results.jsonl'
    with path.open('x',encoding='utf-8') as f:
        f.write(json.dumps(probe,ensure_ascii=False)+'\n');f.flush()
        for c in cases:
            for model in MODELS:
                if model not in enabled or (model==NVIDIA and c['id']==probe['id']) or (model==GEMMA and c['id']=='mixed-question'):continue
                if attempts>=46:raise ValueError('Continuation request cap reached')
                attempts+=1;start=time.monotonic()
                try:
                    res=run.request('/chat/completions',run.make_payload(model,c),key)
                    out=run.parse_response(res)
                    row={'requested_model':model,'returned_model':res.get('model'),'provider':res.get('provider'),'id':c['id'],'category':c['category'],'latency_ms':round((time.monotonic()-start)*1000),'cost':0,'output':out,**run.score(c,out)}
                    rows.append(row);f.write(json.dumps(row,ensure_ascii=False)+'\n');f.flush()
                    print('completed',model,c['id'],'exact',row['exact'],'ms',row['latency_ms'],flush=True)
                except urllib.error.HTTPError as e:
                    failure=error_summary(e)
                    failures[model]=failure;enabled.remove(model)
                    print('model stopped',model,json.dumps(failure,ensure_ascii=False),flush=True)
                    # Account-wide authentication or daily quota failure stops both models.
                    if e.code in (401,402,403) or failure.get('category')=='daily':enabled.clear()
                except ValueError as e:
                    # Unknown/nonzero cost or malformed/truncated response: stop whole run to avoid unexpected charges.
                    failures[model]={'reason':str(e)[:150]};enabled.clear()
                    print('stopped',model,type(e).__name__,flush=True)
                except (KeyError,TypeError,OSError) as e:
                    failures[model]={'reason':type(e).__name__};enabled.discard(model)
                    print('model stopped',model,type(e).__name__,flush=True)
                time.sleep(max(0,4-(time.monotonic()-start)))
            if not enabled:break
    summary={'prior_attempts':2,'additional_attempts':attempts,'total_attempts':2+attempts,'initial_model_31B':'HTTP 429; no successful response','models':{},'failures':failures,'note':'Raw output exact and lexical match on synthetic examples; no production guard or phone test.'}
    for model in MODELS:
        rr=[r for r in rows if r['requested_model']==model]
        cats=collections.defaultdict(collections.Counter)
        for r in rr:
            for cat in ('all',r['category']):
                cats[cat]['completed']+=1
                for v in ('exact','lexical','preservation_change'):cats[cat][v]+=r[v]
        summary['models'][model]={'planned':planned[model],'completed':len(rr),'counts':dict(cats),'median_latency_ms':statistics.median(r['latency_ms'] for r in rr) if rr else None}
    (root/'continuation-summary.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2)+'\n')
    print('Summary:',json.dumps(summary,ensure_ascii=False),flush=True)
if __name__=='__main__':main()
