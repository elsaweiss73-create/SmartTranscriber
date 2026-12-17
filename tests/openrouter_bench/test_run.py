import unittest
import run
class Tests(unittest.TestCase):
    def test_budget_and_public_synthetic_only(self):
        c=run.load_cases(); self.assertEqual(len(c),24);self.assertEqual(len(c)*len(run.MODELS),48)
        with self.assertRaises(ValueError):run.make_payload(run.MODELS[0],{'source':'observed-chat'})
    def test_price_fail_closed(self):
        cat={'data':[{'id':m,'pricing':{'prompt':'0','completion':'0','request':'0'}} for m in run.MODELS]}
        run.check_catalog(cat)
        cat['data'][0]['pricing']['completion']='0.001'
        with self.assertRaises(ValueError):run.check_catalog(cat)
        cat['data'][0]['pricing'].pop('completion')
        with self.assertRaises(ValueError):run.check_catalog(cat)
    def test_payload(self):
        p=run.make_payload(run.MODELS[0],run.load_cases()[0]);self.assertEqual(p['provider']['max_price'],{'prompt':0,'completion':0});self.assertFalse(p['provider']['allow_fallbacks'])
        self.assertNotIn('models',p);self.assertNotIn('expected',p['messages'][1]['content'])
        with self.assertRaises(ValueError):run.make_payload('paid-model',run.load_cases()[0])
    def test_response(self):
        r={'usage':{'cost':0},'choices':[{'finish_reason':'stop','message':{'content':'טקסט תקין.'}}]}
        self.assertEqual(run.parse_response(r),'טקסט תקין.')
        r['usage']['cost']=0.01
        with self.assertRaises(ValueError):run.parse_response(r)
        del r['usage']['cost']
        with self.assertRaises(ValueError):run.parse_response(r)
    def test_score_niqqud(self):
        c={'category':'niqqud','input':'ספר','expected':['סֵפֶר']}
        self.assertFalse(run.score(c,'ספר')['exact']);self.assertTrue(run.score(c,'ספר')['lexical'])
if __name__=='__main__':unittest.main()
