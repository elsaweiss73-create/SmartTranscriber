#!/usr/bin/env python3
"""Second continuation: compare a larger model with Lightning on 22 paired cases.
Only spend the unconsumed portion of the 48-attempt budget. No secret persistence."""
import collections,json,os,pathlib,statistics,sys,time,urllib.error
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[2]/"openrouter_bench"))
import run
from continue_free import error_summary
ULTRA='nvidia/nemotron-3-ultra-550b-a55b:free'
MID='nvidia/nemotron-3.5-lightning:free'
BACKUP='z-ai/glm-5.3:free'
run.MODELS=(ULTRA,BACKUP)
def main():
    root=pathlib.Path(sys.argv[1]); prev=json.loads((root/'continuation-summary.json').read_text())
    before=prev['total_attempts']
    if before!=26:raise ValueError('Unexpected previous request count')
    limit=48-before
    original=[json.loads(line) for line in (root/'continuation-results.jsonl').read_text().splitlines()]
    mids={r['id']:r for r in original if r['requested_model']==MID}
    cases=[c for c in run.load_cases() if c['id'] not in ('mixed-question','keep-jewish')]
    assert len(cases)==22 and all(c['id'] in mids for c in cases)
    key=os.environ.get('OPENROUTER_API_KEY')
    if not key:raise RuntimeError('No key')
    catalog=run.request('/models')
    candidates=[]
    for mid in (ULTRA,BACKUP):
        run.MODELS=(mid,)
        try:run.check_catalog(catalog);candidates.append(mid)
        except ValueError:pass
    if not candidates:raise RuntimeError('No free candidate')
    run.MODELS=tuple(candidates)
    rows=[]; attempts=0; failures={}; active=candidates[0];i=0
    with (root/'larger-model-results.jsonl').open('x',encoding='utf-8') as f:
        while attempts<limit and i<len(cases) and active:
            c=cases[i];attempts+=1;start=time.monotonic()
            try:
                res=run.request('/chat/completions',run.make_payload(active,c),key)
                out=run.parse_response(res)
                row={'requested_model':active,'returned_model':res.get('model'),'provider':res.get('provider'),'id':c['id'],'category':c['category'],'latency_ms':round((time.monotonic()-start)*1000),'cost':0,'output':out,**run.score(c,out)}
                rows.append(row);f.write(json.dumps(row,ensure_ascii=False)+'\n');f.flush()
                print('completed',active,c['id'],'exact',row['exact'],'ms',row['latency_ms'],flush=True);i+=1
            except urllib.error.HTTPError as e:
                failure=error_summary(e);failures[active]=failure
                print('model stopped',active,json.dumps(failure,ensure_ascii=False),flush=True)
                # Only try a different allowlisted zero-price model if first candidate produced no result and failure is provider-side.
                if e.code in (429,503) and failure.get('category')!='daily' and not rows and active==ULTRA and BACKUP in candidates:active=BACKUP
                else:active=None
            except (ValueError,KeyError,TypeError,OSError) as e:
                failures[active]={'reason':type(e).__name__};print('stopped',active,type(e).__name__,flush=True);active=None
            time.sleep(max(0,4-(time.monotonic()-start)))
    summary={'previous_attempts':before,'additional_attempts':attempts,'total_attempts':before+attempts,'failures':failures,'models':{},'note':'Same reference criteria and prompt; 22 overlapping synthetic cases, independent of prior 0.4.0 guard. Partial results if endpoint unavailable.'}
    for model in candidates:
        rr=[r for r in rows if r['requested_model']==model]
        paired=[mids[r['id']] for r in rr]
        cats=collections.defaultdict(collections.Counter)
        for r in rr:
            for cat in ('all',r['category']):
                cats[cat]['completed']+=1
                for v in ('exact','lexical','preservation_change'):cats[cat][v]+=r[v]
        summary['models'][model]={'planned':len(cases),'completed':len(rr),'counts':dict(cats),
          'paired_lightning_exact':sum(r['exact'] for r in paired),'paired_lightning_lexical':sum(r['lexical'] for r in paired),
          'median_latency_ms':statistics.median(r['latency_ms'] for r in rr) if rr else None}
    (root/'larger-model-summary.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2)+'\n')
    print('Summary:',json.dumps(summary,ensure_ascii=False),flush=True)
if __name__=='__main__':main()
