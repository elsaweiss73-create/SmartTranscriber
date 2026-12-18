import unittest,tempfile,pathlib,json
import resume_ultra as r
class Tests(unittest.TestCase):
    def test_checkpoint_and_budget(self):
        pending,previous,lightning=r.plan(None)
        self.assertEqual(len(previous),1)
        self.assertEqual(len(pending),21)
        self.assertNotIn(previous[0]['id'],[c['id'] for c in pending])
        self.assertTrue(all(c['source']=='synthetic' for c in pending))
        self.assertEqual(len(lightning),24)
        self.assertEqual(28+r.MAX_ADDITIONAL,48)
    def test_partial_summary(self):
        with tempfile.TemporaryDirectory() as d:
            _,rows,lightning=r.plan(None)
            s=r.emit_summary(pathlib.Path(d),rows,lightning,0,{'reason':'test_only'})
            self.assertEqual(s['completed_pairs'],1)
            self.assertEqual(s['ultra_exact'],0)
            self.assertEqual(s['ultra_lexical'],1)
            self.assertEqual(s['matched_lightning_exact'],1)
            self.assertEqual(s['conservative_total_attempts'],28)
            self.assertEqual(json.loads((pathlib.Path(d)/'resume-summary.json').read_text()),s)
if __name__=='__main__':unittest.main()
