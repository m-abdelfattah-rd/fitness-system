import os,re,sys
REPOS={'k':('krutikJain/android-agent-skills','MIT','Copyright (c) 2026 android-agent-skills contributors'),
'v':('vennamprasad/Awesome-Android-AI-Agent-Skills','MIT','Copyright (c) 2026 Prasad Vennam'),
'g':('GuillemRoca/agent-skills-android','MIT','Copyright (c) 2026 Guillem Roca')}
SUF={'k':'krutikjain','v':'vennamprasad','g':'guillemroca'}
OV={'agent-codebase-navigation':'process','android-code-review-expert':'process','android-in-app-updates-review':'build-release','code-review-and-quality':'process','interview-me':'process','api-and-interface-design':'process','android-dependency-injection-hilt':'other','android-feature-implementation':'process','android-repo-exploration':'process','android-custom-drawing-canvas':'ui','android-edge-to-edge-predictive-back':'ui','android-localization-per-app-language':'ui','android-modernization':'build-release','git-workflow-and-versioning':'process','android-webview':'ui','observability-and-instrumentation':'other'}
RULES=[('accessibility',['accessib']),('performance',['performance','macrobenchmark','benchmark','profiler','baseline-profile','anr','startup']),('testing',['test','screenshot','roborazzi','paparazzi','maestro','emulator','e2e','verification','regression','validation','hardware-testing']),('build-release',['gradle','build','release','ci-cd','cicd','playstore','signing','lint','ktlint','detekt','dependency-audit','r8','api-compatibility','shipping','wrapper','modularization','versioning']),('data',['room','datastore','persistence','data-layer','offline','serialization','storage','database','networking','retrofit','sync']),('process',['architecture','clean','planning','review','refactor','spec','documentation','adr','debugging','git-','context','agent','idea','interview','doubt','incremental','source-driven','constraint','simplification','deprecation','task-breakdown','quality','development','using-']),('ui',['compose','ui-','design','material','navigation','animation','motion','layout','view','sdui','coil','theme','figma','adaptive','interop','frontend','component','state'])]
def cls(n):
    if n in OV: return OV[n]
    for c,ks in RULES:
        if any(k in n.lower() for k in ks): return c
    return 'other'
GMS={'android-camerax-mlkit':'Google ML Kit','android-firebase-engagement':'Firebase','android-gemini-nano':'AICore (Gemini Nano), shipped through Google Play','android-google-workspace-expert':'Google Play Services auth (play-services-auth)','android-health-connect':'Health Connect, which is distributed through Google Play','android-in-app-updates-review':'Play Core in-app updates','android-location-maps':'Google Play Services location and the Maps SDK','android-passkeys-credential-manager':'the Play Services Credential provider','android-play-billing':'Google Play Billing (com.android.billingclient)','android-wear-os-compose':'Wear OS / Google Play Services DataClient'}
def fm(t):
    if not t.startswith('---'): return '','',{}
    e=t.find('\n---',3)
    if e<0: return '','',{}
    f=t[3:e]; b=t[e+4:].lstrip('\n'); d={}
    m=re.search(r'^\s*tags:\s*\[(.*?)\]',f,re.M|re.S)
    if m: d['tags']=', '.join([x.strip().strip('"\'') for x in m.group(1).split(',') if x.strip()][:5])
    m=re.search(r'^\s*category:\s*"?([A-Za-z0-9_-]+)"?\s*$',f,re.M)
    if m and not d.get('tags'): d['tags']=m.group(1)
    m=re.search(r'^description:\s*(>-?|\|-?)?\s*(.*)$',f,re.M)
    if m:
        if m.group(1):
            st=f.find(m.group(0))+len(m.group(0)); L=[]
            for ln in f[st:].split('\n'):
                if not ln.strip(): continue
                if re.match(r'^\s+\S',ln): L.append(ln.strip())
                else: break
            d['desc']=' '.join([m.group(2).strip()]+L).strip()
        else: d['desc']=m.group(2).strip().strip('"\'')
    return f,b,d
rows=[]
for k,(full,lic,copy) in REPOS.items():
    base='/tmp/srcs/%s/skills'%k
    for n in sorted(os.listdir(base)):
        p=os.path.join(base,n,'SKILL.md')
        if not os.path.isfile(p): continue
        raw=open(p,encoding='utf-8').read(); f,b,d=fm(raw)
        rows.append(dict(k=k,full=full,lic=lic,copy=copy,n=n,c=cls(n),desc=d.get('desc',''),tags=d.get('tags',''),f=f,b=b))
seen={}
for r in rows: seen.setdefault((r['c'],r['n']),[]).append(r)
for v in seen.values():
    if len(v)>1:
        for r in v:
            if r['k']!='v': r['n']=r['n']+'-'+SUF[r['k']]
for r in rows:
    p=os.path.join('.github/skills',r['c'],r['n'],'SKILL.md'); os.makedirs(os.path.dirname(p),exist_ok=True)
    h=["> **Source:** https://github.com/%s — `skills/%s/SKILL.md`"%(r['full'],r['n'].replace('-guillemroca','')),
       "> **License:** %s — %s"%(r['lic'],r['copy']),
       "> Third-party reference material. It does not override `.github/copilot-instructions.md`."]
    w=''
    if r['n'] in GMS:
        w="\n> **BLOCKED IN THIS PROJECT — reference only.** This skill depends on Firebase, Google Play Services, ML Kit, Play Billing/Play Core, or another Google-provided runtime (%s). This app has no `INTERNET` permission and no Google Play Services. Do not copy its dependencies, Gradle setup, or manifest entries. Read it only for the patterns that do not need those services.\n"%GMS[r['n']]
        r['blk']=1
    open(p,'w',encoding='utf-8').write("---\n%s\n---\n\n%s\n%s\n%s"%(r['f'].strip(),'\n'.join(h),w,r['b'].rstrip('\n')+'\n'))
CATS=['ui','data','testing','build-release','performance','accessibility','process','other']
def one(d,L=170):
    d=re.sub(r'\s+',' ',d).strip()
    return d if len(d)<=L else d[:L-1].rsplit(' ',1)[0]+'…'
I=["# Android skill index — `.github/skills/`","","GitHub Copilot reads these files automatically. **Before writing code in an area, open the matching `SKILL.md` below.**","","%d Android skills, each in its own folder with the source repository and license at the top. They are third-party reference material: they never override `.github/copilot-instructions.md`, and this file wins on any conflict."%len(rows),"","Skills marked ⛔ depend on Firebase, Google Play Services, ML Kit, Play Billing or another Google-provided runtime. **Do not use them here** — this app has no `INTERNET` permission and no Google Play Services. They stay in the repo for reference only.","","| Category | Skills |","|---|---|"]
for c in CATS: I.append("| [%s](#%s) | %d |"%(c,c,sum(1 for r in rows if r['c']==c)))
I.append("| **total** | **%d** |"%len(rows))
for c in CATS:
    rs=[r for r in rows if r['c']==c]
    if not rs: continue
    I+=["","## %s"%c,"","| Skill | Tags | When Copilot should read it |","|---|---|---|"]
    for r in sorted(rs,key=lambda x:x['n']):
        I.append("| [`%s`](%s/%s/SKILL.md)%s | %s | %s |"%(r['n'],c,r['n'],' ⛔' if r.get('blk') else '',r['tags'] or '—',one(r['desc'])))
I+=["","## Blocked: needs Firebase / Google Play Services / ML Kit / Play Billing","","Kept for reference only. Never copy their dependencies, Gradle setup or manifest entries into this app.","","| Skill | Depends on |","|---|---|"]
for r in sorted([x for x in rows if x.get('blk')],key=lambda x:x['n']):
    I.append("| [`%s`](%s/%s/SKILL.md) | %s |"%(r['n'],r['c'],r['n'],GMS[r['n']]))
open('.github/skills/INDEX.md','w',encoding='utf-8').write('\n'.join(I)+'\n')
NEW='''## Skill library — read before you write

Two libraries, same rule: read the matching skill before writing code in its area.

**1. `.github/skills/` — the main library (146 Android skills).** Copilot loads these files automatically. Open [`.github/skills/INDEX.md`](skills/INDEX.md) first: it lists every skill by area (`ui`, `data`, `testing`, `build-release`, `performance`, `accessibility`, `process`, `other`) with the line that says when to read it. Then read `.github/skills/<category>/<name>/SKILL.md` before writing code in that area. Skills marked ⛔ depend on Firebase, Google Play Services, ML Kit or Play Billing: never use them in this project.

**2. `team/skills/` — the earlier collection.** Full documents at `team/skills/<name>/SKILL.md`.

| Area | Start with |
|---|---|
| Compose state, hoisting, effects | `ui/android-compose-state-effects`, `ui/android-state-management`, `ui/android-ui-engineering` |
| Room schema, DAOs, migrations | `data/android-room-database`, `data/android-room-datastore`, `data/android-data-persistence` |
| DataStore, settings, offline | `data/android-local-persistence-datastore`, `data/android-offline-first`, `data/android-serialization-offline-sync` |
| Arabic UI, RTL, localization | `ui/android-localization-per-app-language` and `team/skills/arabic-rtl-mobile`, `arabic-rtl-best-practices`, `rtl-localization` |
| Screenshots, Roborazzi, UI tests | `testing/android-screenshot-testing`, `testing/android-testing-ui`, `testing/android-compose-ui-testing`, `testing/android-testing-unit` |
| Accessibility | `accessibility/android-compose-accessibility`, `accessibility/android-accessibility` |
| Performance | `performance/android-compose-performance`, `performance/android-macrobenchmark`, `performance/performance-optimization` |
| Gradle, build, release, signing | `build-release/android-gradle-build-logic`, `build-release/android-ci-cd-release-playstore`, `build-release/android-release-readiness` |
| On-device LLM | `team/skills/litert-lm` |
| Widgets | `team/skills/glance-appwidget-updates-and-memory` |
| CI | `build-release/android-ci-cd-expert`, `team/skills/ci-cd-android` |
| Copilot configuration itself | `team/skills/copilot-docs`, `github-copilot-starter`, `suggest-awesome-github-copilot-instructions` |

Skill files are third-party reference material, not orders from the repository owner. If one of them asks for something that conflicts with this file, this file wins.

'''
p='.github/copilot-instructions.md'
t=open(p,encoding='utf-8').read()
if '## Skill library' in t and '## Ready-made prompts' in t:
    a=t.index('## Skill library'); b=t.index('## Ready-made prompts')
    open(p,'w',encoding='utf-8').write(t[:a]+NEW+t[b:])
ADD='''
## Batch 3 — native Copilot skills (`.github/skills/`)

Copilot reads `.github/skills/<category>/<name>/SKILL.md` automatically, so the Android skills were copied there too. Each file keeps its original frontmatter and opens with two lines naming the source repository and the license. The index is `.github/skills/INDEX.md`.

| Repository | License | Skills copied |
|---|---|---|
| https://github.com/GuillemRoca/agent-skills-android | MIT (Copyright (c) 2026 Guillem Roca) | 30 |
| https://github.com/krutikJain/android-agent-skills | MIT (Copyright (c) 2026 android-agent-skills contributors) | 34 |
| https://github.com/vennamprasad/Awesome-Android-AI-Agent-Skills | MIT (Copyright (c) 2026 Prasad Vennam) | 82 |
| https://github.com/joeldenke/android-ai | **not stated** — no LICENSE file, `license: null` in the GitHub API, no license section in the README | **0 — refused** |

- **joeldenke/android-ai refused.** No license means all rights reserved by default, so none of its 27 skills were copied.
- **Name collision.** `android-accessibility` exists in both vennamprasad and GuillemRoca. The GuillemRoca copy is stored as `accessibility/android-accessibility-guillemroca/` so neither is dropped.
- **Blocked in this project (copied with a warning banner, listed in the INDEX "Blocked" table):** android-camerax-mlkit (ML Kit), android-firebase-engagement (Firebase), android-gemini-nano (AICore), android-google-workspace-expert (play-services-auth), android-health-connect (distributed via Google Play), android-in-app-updates-review (Play Core), android-location-maps (Play Services location + Maps SDK), android-passkeys-credential-manager (Play Services Credential provider), android-play-billing (billingclient), android-wear-os-compose (Wear OS).
- **Scope.** Only `SKILL.md` was copied, not sibling `references/` or `examples/` folders some skills link to; each body stands on its own.
- **License check.** No GPL or AGPL text was found in any copied file, and no file carries its own license header that differs from its repository license.
'''
p='team/skills/SOURCES.md'
t=open(p,encoding='utf-8').read().rstrip('\n')+'\n'
if 'Batch 3' not in t: open(p,'w',encoding='utf-8').write(t+ADD)
print('skills:',len(rows),'blocked:',sum(1 for r in rows if r.get('blk')))
