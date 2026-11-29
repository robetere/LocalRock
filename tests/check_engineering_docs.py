"""Structural companion gate; no network, robot, or formal assessment."""
import argparse, hashlib, json, re, subprocess
from pathlib import Path
from collections import defaultdict
ROOT=Path(__file__).resolve().parents[1]
def main(out):
    out.mkdir(parents=True,exist_ok=True)
    paths=set(subprocess.check_output(["git","ls-files","-z"],cwd=ROOT).decode("utf-8").split("\0"))
    req=json.loads((ROOT/"docs/engineering/requirements.json").read_text(encoding="utf-8"))
    errors=[];ids=set();reverse=defaultdict(list)
    if not req: errors.append("No requirements")
    for r in req:
        ident=r["id"]
        if ident in ids or not re.fullmatch(r"(LR|PR)-[A-Z]+-\d{3}",ident):errors.append("Invalid/duplicate "+ident)
        ids.add(ident)
        if not all(r.get(k) for k in ("statement","implementation","tests","design","issue")) or r["status"]!="not-assessed":errors.append("Incomplete "+ident)
        for p in [r["design"],*r["implementation"],*r["tests"]]:
            if p not in paths or not (ROOT/p).is_file():errors.append("Missing "+p)
            reverse[p].append(ident)
    sources=sorted(p for p in paths if Path(p).suffix in (".kt",".kts",".py",".json") and (ROOT/p).is_file())
    records=[]
    for p in sources:
        b=(ROOT/p).read_bytes()
        records.append({"path":p,"sha256":hashlib.sha256(b).hexdigest(),"requirements":reverse[p]})
        if p.startswith("catalogues/") and p.endswith(".json"):
            try:json.loads(b)
            except ValueError:errors.append("Invalid JSON "+p)
    report={"commit":subprocess.check_output(["git","rev-parse","HEAD"],cwd=ROOT,text=True).strip(),"structural_result":"fail" if errors else "pass","formal_conformity":"not assessed","manual_assessment":"not assessed","sources":records,"requirements":req,"reverse_traceability":dict(reverse),"errors":errors}
    (out/"engineering-report.json").write_text(json.dumps(report,indent=2,sort_keys=True)+"\n",encoding="utf-8")
    print("Structural",report["structural_result"],len(records),"files",len(req),"requirements",errors)
    return int(bool(errors))
if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("--out",type=Path,required=True);raise SystemExit(main(p.parse_args().out))
