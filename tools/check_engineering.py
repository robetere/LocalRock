#!/usr/bin/env python3
"""Platform-neutral structural evidence generator (Python 3.9+, standard library)."""
import argparse
import csv
import hashlib
import json
import os
import re
import subprocess
from pathlib import Path

VERSION = '0.1.1'


def generate(root, out):
    root, out = root.resolve(), out.resolve()
    out.mkdir(parents=True, exist_ok=True)
    errors = []
    def require(value, message):
        if not value:
            errors.append(message)
    def file(ref):
        if not isinstance(ref, str) or not ref or Path(ref).is_absolute():
            return False
        p = (root / ref).resolve()
        return p.is_relative_to(root) and p.is_file()
    def load(ref):
        if not file(ref):
            raise ValueError(f'Missing or unsafe reference: {ref}')
        return json.loads((root / ref).read_text(encoding='utf-8'))
    def write(name, value):
        (out / name).write_text(json.dumps(value, indent=2, sort_keys=True) + '\n', encoding='utf-8')
    def scan(patterns):
        paths = set()
        for pattern in patterns:
            if not isinstance(pattern, str) or Path(pattern).is_absolute() or '..' in Path(pattern).parts:
                raise ValueError(f'Invalid glob: {pattern}')
            for p in root.glob(pattern):
                if p.is_file() and p.resolve().is_relative_to(root):
                    paths.add(p.relative_to(root).as_posix())
        return paths
    try:
        cfg = load('docs/engineering/engineering.json')
        require(cfg['framework_version'] == VERSION, 'Framework version mismatch')
        require(bool(re.fullmatch(r'[0-9a-f]{40}', cfg['framework_revision'])), 'Pin framework to an immutable commit SHA')
        sources, tests = scan(cfg['source_globs']), scan(cfg['test_globs'])
        require(bool(sources), 'Empty source inventory')
        require(bool(tests), 'Empty test inventory')
        owners = {}
        for group, paths in cfg['components'].items():
            require(bool(group.strip()) and bool(paths), 'Empty component name or membership')
            for p in paths:
                require(p not in owners, f'Duplicate ownership: {p}')
                require(p in sources, f'Unknown source: {p}')
                owners[p] = group
        for p in sorted(sources - owners.keys()):
            errors.append(f'Unclassified source: {p}')
        for p in cfg['required_docs']:
            require(file(p), f'Missing required document: {p}')
        docs = load(cfg['documentation_register'])
        roles = ["user-guide","architecture","interfaces-data","file-placement","verification","release-notes","roadmap","security-privacy","research-labs"]
        seen_roles = set()
        doc_inventory = []
        for d in docs:
            role = d['role']
            require(role in roles and role not in seen_roles, f'Invalid/duplicate documentation role: {role}')
            seen_roles.add(role)
            if d['applicability'] == 'not-applicable':
                require(isinstance(d.get('reason'), str) and bool(d['reason'].strip()), f'Missing exclusion rationale: {role}')
                doc_inventory.append(d)
                continue
            require(d['applicability'] == 'applicable', f'Invalid documentation applicability: {role}')
            require(file(d['path']), f'Missing document: {role}')
            require(all(isinstance(d.get(k), str) and d[k].strip() for k in ('owner','limitations')), f'Missing owner or limitations: {role}')
            require(d['review'] == 'pending', f'Unsupported semantic review claim in structural register: {role}')
            refs = d['evidence']
            require(isinstance(refs, list) and bool(refs) and all(file(p) for p in refs), f'Missing documentation evidence: {role}')
            row = dict(d)
            row['hashes'] = {p: hashlib.sha256((root/p).read_bytes()).hexdigest() for p in [d['path'], *refs] if file(p)}
            doc_inventory.append(row)
        require(set(roles) == seen_roles, 'Missing documentation roles')
        write('documentation-inventory.json', doc_inventory)
        reqs = load(cfg['requirements'])
        require(bool(reqs), 'No requirements')
        ids, covered = set(), set()
        for r in reqs:
            ident = r['id']
            require(bool(re.fullmatch(r'REQ-[A-Z0-9]+-[0-9]{3,}', ident)) and ident not in ids, f'Invalid or duplicate ID: {ident}')
            ids.add(ident)
            require(bool(r['statement'].strip()) and bool(r['manual_acceptance'].strip()), f'Incomplete requirement: {ident}')
            require(file(r['design']), f'Missing design: {ident}')
            require(bool(r['implementation']) and bool(r['tests']), f'Empty traceability: {ident}')
            for p in r['implementation']:
                require(p in sources, f'{ident}: unknown source {p}')
                if p in owners:
                    covered.add(owners[p])
            for p in r['tests']:
                require(p in tests, f'{ident}: unknown test {p}')
        for group in sorted(set(cfg['components']) - covered):
            errors.append(f'Component without requirement mapping: {group}')
        alignment = load(cfg['alignment'])
        controls = set()
        for a in alignment:
            ident = a['id']
            require(bool(re.fullmatch(r'ALN-[0-9]{2,}', ident)) and ident not in controls, f'Invalid or duplicate control: {ident}')
            controls.add(ident)
            require(all(isinstance(a[k], str) and a[k].strip() for k in ('reference','scope','manual_review')), f'Incomplete control: {ident}')
            require(a['applicability'] in ('applicable','not-applicable','not-assessed'), f'Invalid applicability: {ident}')
            require(a['status'] == 'not-assessed', f'Unsupported formal assessment claim: {ident}')
            require(bool(a['evidence']) and all(file(p) for p in a['evidence']), f'Missing alignment evidence: {ident}')
        require({f'ALN-{n:02}' for n in range(1,10)} <= controls, 'Missing core alignment controls')
        inventory = [{'path': p, 'component': owners.get(p), 'sha256': hashlib.sha256((root/p).read_bytes()).hexdigest()} for p in sorted(sources)]
        write('source-inventory.json', inventory)
        write('test-inventory.json', sorted(tests))
        write('component-inventory.json', cfg['components'])
        with (out/'traceability.csv').open('w', encoding='utf-8', newline='') as f:
            w = csv.writer(f)
            w.writerow(['ID','Statement','Design','Implementation','Tests','Manual acceptance','Result'])
            for r in reqs:
                w.writerow([r['id'],r['statement'],r['design'],'; '.join(r['implementation']),'; '.join(r['tests']),r['manual_acceptance'],'not evaluated'])
        write('alignment-register.json', alignment)
    except (KeyError, TypeError, ValueError, OSError, AttributeError) as exc:
        errors.append(f'Configuration or evidence error: {exc}')
    try:
        sha = subprocess.check_output(['git','rev-parse','HEAD'], cwd=root, text=True, stderr=subprocess.DEVNULL).strip()
        dirty = bool(subprocess.check_output(['git','status','--porcelain','--untracked-files=no'], cwd=root, text=True))
    except (OSError, subprocess.CalledProcessError):
        sha, dirty = 'unavailable', None
        errors.append('Cannot establish source commit')
    report = {'framework_version': VERSION, 'commit': sha, 'tracked_worktree_dirty': dirty, 'structural_result': 'fail' if errors else 'pass', 'formal_conformity': 'not-assessed', 'documentation_semantic_review': 'not-assessed', 'errors': errors}
    write('summary.json', report)
    summary = '\n'.join(['## Engineering documentation gate', f'- Commit: {sha}', f'- Structural result: {report["structural_result"]}', '- Formal conformity: not assessed', *[f'- {e}' for e in errors]]) + '\n'
    (out/'summary.md').write_text(summary, encoding='utf-8')
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a', encoding='utf-8') as f:
            f.write(summary)
    print(summary)
    return int(bool(errors))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--root', type=Path, default=Path('.'))
    parser.add_argument('--out', type=Path, required=True)
    args = parser.parse_args()
    raise SystemExit(generate(args.root, args.out))
