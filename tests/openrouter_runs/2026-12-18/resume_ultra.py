#!/usr/bin/env python3
"""Resume the 2026-12-18 partial Ultra evaluation, not a fresh 48-call run.
The first 27 submitted calls are known (25 outputs, two 429).
Reserve one extra slot for the interrupted attempt, and allow at most 20 more
calls. Every attempt is recorded before sending. No secrets in output/artifacts.
"""
import argparse,json,os,pathlib,statistics,sys,time,urllib.error
HERE=pathlib.Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parents[1]/'openrouter_bench'))
import run
from continue_free import error_summary
ULTRA='nvidia/nemotron-3-ultra-550b-a55b:free'
LIGHTNING='nvidia/nemotron-3.5-lightning:free'
MAX_ADDITIONAL=20
def read_rows(p):
    return [json.loads(s) for s in p.read_text().splitlines() if s.strip()]
def plan(root):
    cases=[c for c in run.load_cases() if c['id'] not in ('mixed-question','keep-jewish')]
    previous=read_rows(HERE/'larger-model-results.jsonl')
    if len(previous)!=1 or previous[0].get('requested_model')!=ULTRA or previous[0].get('cost')!=0:raise ValueError('Unexpected verified checkpoint')
    prior_ids={r['id'] for r in previous}
    nvidia={r['id']:r for r in read_rows(HERE/'continuation-results.jsonl') if r.get('requested_model')==LIGHTNING}
    assert len(cases)==22 and all(c['id'] in nvidia for c in cases)
    return [c for c in cases if c['id'] not in prior_ids],previous,nvidia
def emit_summary(root,rows,nvidia,attempts,error):
    paired=[nvidia[r['id']] for r in rows]
    result={'planned_pairs':22,'completed_pairs':len(rows),'new_attempts':attempts,'max_new_attempts':MAX_ADDITIONAL,'previous_confirmed_attempts':27,'reserved_interrupted_attempt':1,'conservative_total_attempts':28+attempts,'error':error,'ultra_exact':sum(r['exact'] for r in rows),'ultra_lexical':sum(r['lexical'] for r in rows),'ultra_preservation_changes':sum(r['preservation_change'] for r in rows),'matched_lightning_exact':sum(r['exact'] for r in paired),'matched_lightning_lexical':sum(r['lexical'] for r in paired),'median_ultra_latency_ms':statistics.median(r['latency_ms'] for r in rows)}
    (root/'resume-summary.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
    return result
def main():
    ap=argparse.ArgumentParser();ap.add_argument('--output',type=pathlib.Path,required=True);arg=ap.parse_args()
    key=os.getenv('OPENROUTER_API_KEY')
    if not key:sys.exit('Missing OPENROUTER_API_KEY Actions secret; no inference sent.')
    run.MODELS=(ULTRA,);run.check_catalog(run.request('/models'))
    root=arg.output
    root.mkdir(parents=True,exist_ok=False)
    pending,rows,nvidia=plan(root)
    attempts=0;error=None
    try:
        with (root/'new-results.jsonl').open('x',encoding='utf-8') as output,(root/'attempt-ledger.jsonl').open('x',encoding='utf-8') as ledger:
            for c in pending[:MAX_ADDITIONAL]:
                attempts+=1;start=time.monotonic()
                ledger.write(json.dumps({'model':ULTRA,'case':c['id'],'attempt':attempts})+'\n');ledger.flush();os.fsync(ledger.fileno())
                try:
                    reply=run.request('/chat/completions',run.make_payload(ULTRA,c),key)
                    out=run.parse_response(reply)
                    row={'requested_model':ULTRA,'returned_model':reply.get('model'),'provider':reply.get('provider'),'id':c['id'],'category':c['category'],'latency_ms':round((time.monotonic()-start)*1000),'cost':0,'output':out,**run.score(c,out)}
                    rows.append(row);output.write(json.dumps(row,ensure_ascii=False)+'\n');output.flush();os.fsync(output.fileno())
                    print('completed',c['id'],flush=True)
                except urllib.error.HTTPError as e:
                    error=error_summary(e);break
                except (ValueError,OSError,KeyError,TypeError) as e:
                    error={'reason':type(e).__name__};break
                time.sleep(max(0,4-(time.monotonic()-start)))
    finally:
        result=emit_summary(root,rows,nvidia,attempts,error)
        print(json.dumps(result,ensure_ascii=False),flush=True)
    if error:sys.exit(1)
if __name__=='__main__':main()
