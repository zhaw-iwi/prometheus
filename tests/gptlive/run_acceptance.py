"""Isolated acceptance; offline unless --paid-core is explicitly selected. Requires local MySQL administration and Python pymysql.

Always provisions a random schema and restricted user. Never targets the configured
application schema. Test provider endpoints exist solely on the test classpath.
"""
from pathlib import Path
from urllib.parse import urlparse
from urllib.request import urlopen
import argparse
import csv
import hashlib
import json
import os
import re
import secrets
import shutil
import socket
import subprocess
import sys
import time
import uuid
import zipfile
import xml.etree.ElementTree as ET
import pymysql
from paid_budget import reserve
from study_budget import study_allocation
import commanding_preflight
from process_guard import run_owned


def escalation_cases(root):
    fixture = json.loads((root / 'src/test/resources/coordination/escalation-cases.json').read_text(encoding='utf-8'))
    cases = fixture['cases']
    if fixture.get('baselineIsAcceptance') is not False or len({case['id'] for case in cases}) != len(cases):
        raise ValueError('Escalation fixtures must have unique cases and cannot claim baseline acceptance')
    for case in cases:
        if not case['input'] or not case['expected'] or not re.fullmatch(r'ES-\d{2}', case['milestone']):
            raise ValueError('Invalid escalation regression case')
    return fixture


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--java-tests', default='LiveCockpitSmokeIntegrationTest', help='Comma-separated Maven test names, all, or none')
    parser.add_argument('--browser', action='store_true', help='Run real-app smoke enabled and disabled, then focused UI regressions')
    parser.add_argument('--study', action='store_true', help='Select online-study fixtures/specs; real inference uses --paid-core coordination-text')
    parser.add_argument('--study-models', action='store_true', help='Network smoke for real detector model loading/inference on generated browser video')
    parser.add_argument('--study-camera', action='store_true', help='Use live-camera study materials and camera browser checks; media remains synthetic in automation')
    parser.add_argument('--study-wave',type=int,default=8,help='Capacity wave size, 3..8 or one named camera scenario')
    parser.add_argument('--study-capacity',type=int,metavar='SECONDS',help='Dedicated offline capacity workload; acceptance requires at least 1800 seconds')
    parser.add_argument('--study-package', action='store_true', help='Offline study-release journey and restart with a loopback text stub')
    parser.add_argument('--study-acceptance', action='store_true', help='Complete offline study regression, analysis and configuration-free package smoke')
    parser.add_argument('--study-level', choices=['L1','L2','L3'], help='V2 provider journey or focused offline browser level')
    parser.add_argument('--embodiment', action='store_true', help='Robot browser regression or real-provider persisted-plan rendering smoke')
    parser.add_argument('--update-study-snapshots',action='store_true',help='Write camera study screenshot baselines for review')
    parser.add_argument('--browser-grep', help='Optional Playwright title filter for focused reruns')
    parser.add_argument('--browser-mode', choices=['both', 'enabled', 'disabled'], default='both', help='Select fixture modes for focused browser checks')
    parser.add_argument('--live-only', action='store_true', help='With --browser, omit already verified legacy browser regression specs')
    parser.add_argument('--classroom-capacity', action='store_true', help='Dedicated offline six-client minute with MySQL Questions measurement')
    parser.add_argument('--database-properties', default='src/main/resources/application-test.properties',
                        help='Local MySQL administration properties; only loopback hosts are accepted')
    parser.add_argument('--paid-core', choices=['live', 'face', 'social', 'space', 'task', 'space-task', 'rps', 'user-guess', 'agent-guess', 'care-guess', 'coordination', 'coordination-text', 'repair-baseline', 'repair-live', 'repair-continuous', 'repair-text', *commanding_preflight.MODES], help='Explicitly paid real OpenAI core journey; local disposable database only')
    parser.add_argument('--coordination-scenario', choices=['baseline', 'lifecycle', 'recognition', 'revision', 'capture', 'delivery', 'multimodal', 'dialogue', 'interaction', 'escalation-recovery', 'escalation-dialogue', 'escalation-social'], default='baseline')
    commanding_authorization = parser.add_mutually_exclusive_group()
    commanding_authorization.add_argument('--commanding-retests', action='store_true', help='Use the separately authorized two-attempt/$10 envelope for HP-02 and HP-03')
    commanding_authorization.add_argument('--commanding-hp3-retest', action='store_true', help='Use the separately authorized one-attempt/$5 HP-03 follow-up envelope')
    args = parser.parse_args()
    if args.study_package:
        if (args.paid_core or args.study_acceptance or args.study_capacity is not None or args.study_camera
                or args.browser or args.browser_grep or args.study_level or args.java_tests != 'LiveCockpitSmokeIntegrationTest'):
            parser.error('--study-package owns its offline selection')
        args.study = True
        args.java_tests = 'none'
    if args.embodiment and (args.study or args.study_acceptance or args.study_capacity is not None
                            or args.study_camera or args.study_models or args.classroom_capacity
                            or not (args.browser or args.paid_core == 'coordination-text')):
        parser.error('--embodiment requires --browser or --paid-core coordination-text, without study/capacity modes')
    if args.update_study_snapshots and not(args.study and args.study_camera and args.browser):parser.error('Snapshot updates require the camera study browser suite')
    if args.study_models and not (args.study_camera and args.study and args.browser) :parser.error('--study-models requires --study --study-camera --browser')
    if args.study_camera and not (args.study or args.study_capacity):parser.error('--study-camera requires --study or --study-capacity')
    if args.study_camera and args.study_acceptance:
        parser.error('Camera checks run separately from the V3 integrated workload')
    if args.study_wave!=8 and args.study_capacity is None:
        parser.error('--study-wave requires --study-capacity')
    solo_camera = args.study_camera and args.study_capacity is not None and args.study_wave == 1
    if args.study_capacity is not None:
        if solo_camera and args.study_level is None:
            parser.error('Single-session camera capacity requires --study-level L1, L2 or L3')
        if not solo_camera and not 3 <= args.study_wave <= 8:
            parser.error('--study-wave must be 3..8 or one named camera scenario')
        if not 60<=args.study_capacity<=3600 or args.paid_core or args.browser or args.study_acceptance or args.java_tests!='LiveCockpitSmokeIntegrationTest':
            parser.error('--study-capacity requires 60..3600 seconds and owns its offline selection')
        args.study=True;args.java_tests='none'
    if args.study_acceptance:
        if args.paid_core or args.classroom_capacity or args.browser_grep or args.study_level or args.java_tests!='LiveCockpitSmokeIntegrationTest':
            parser.error('--study-acceptance owns its complete offline selection')
        args.study=True;args.browser=False
        args.java_tests='Study*Test,CareGame*Test,Arena*Test'
    if args.study_level is not None and not (solo_camera or args.study and (args.paid_core or args.browser)):
        parser.error('--study-level requires --study and --paid-core or --browser')
    if args.study:
        if args.paid_core and args.paid_core != 'coordination-text':
            parser.error('--study paid inference requires --paid-core coordination-text')
        if args.classroom_capacity or args.live_only or args.coordination_scenario != 'baseline':
            parser.error('--study cannot select unrelated capacity/Live/Coordination scenarios')
        if args.java_tests == 'LiveCockpitSmokeIntegrationTest':
            args.java_tests = 'Study*Test,CareGame*Test,Arena*Test'
        if args.java_tests == 'none' and not (args.browser or args.paid_core or args.study_capacity or args.study_package):
            parser.error('--study requires a test, browser, or provider selection')
        if args.browser:
            args.browser_mode = 'disabled'
    repair = bool(args.paid_core and args.paid_core.startswith('repair-'))
    commanding = args.paid_core in commanding_preflight.MODES
    if args.commanding_retests and args.paid_core not in ('commanding-hp2','commanding-hp3'):
        parser.error('--commanding-retests only authorizes commanding-hp2 or commanding-hp3')
    if args.commanding_hp3_retest and args.paid_core != 'commanding-hp3':
        parser.error('--commanding-hp3-retest only authorizes commanding-hp3')
    envelope_name = 'commanding-hp3-retest' if args.commanding_hp3_retest else 'commanding-retests' if args.commanding_retests else 'commanding-paid'
    commanding_plan = 'tests/gptlive/' + envelope_name + '-plan.json'
    commanding_ledger = 'target/' + envelope_name + '-budget.json'
    if args.classroom_capacity and (args.paid_core or args.browser):
        parser.error('--classroom-capacity requires a separate offline run')
    if args.classroom_capacity and args.java_tests != 'ClassroomCapacityIntegrationTest':
        parser.error('--classroom-capacity requires --java-tests ClassroomCapacityIntegrationTest alone')
    if args.paid_core and args.browser:
        parser.error('--paid-core and mocked --browser acceptance must run separately')
    if args.browser_mode != 'both' and not args.browser:
        parser.error('--browser-mode requires --browser')
    if args.coordination_scenario != 'baseline' and args.paid_core not in ('coordination', 'coordination-text'):
        parser.error('--coordination-scenario requires a paid Coordination journey')
    if args.coordination_scenario == 'interaction' and args.paid_core != 'coordination':
        parser.error('--coordination-scenario interaction requires the Live Coordination journey')
    escalation = args.coordination_scenario.startswith('escalation-')
    if escalation and args.paid_core != 'coordination':
        parser.error('Escalation acceptance requires the Live Coordination journey')
    root = Path(__file__).resolve().parents[2]
    os.chdir(root)
    recovery_fixture = escalation_cases(root)
    study_defaults_file = root / 'src/study-release/resources/config/application.properties'
    provider_props = {}
    if args.paid_core:
        # Preflight before provisioning or billing: a worktree may lack ignored local config.
        for name in ('openai.properties', 'application.properties'):
            config = root / 'src/main/resources' / name
            if config.exists():
                for line in config.read_text(encoding='utf-8-sig').splitlines():
                    if '=' in line and not line.lstrip().startswith('#'):
                        key, value = line.split('=', 1)
                        provider_props[key.strip()] = value.strip()
        key = os.environ.get('OPENAI_API_KEY') or provider_props.get('openai.key')
        if args.study:
            study_defaults = dict(line.split('=', 1) for line in study_defaults_file.read_text().splitlines()
                                  if line.strip() and not line.lstrip().startswith('#'))
            model = os.environ.get('OPENAI_MODEL') or study_defaults['openai.model']
            effort = os.environ.get('OPENAI_REASONING_EFFORT') or study_defaults['openai.reasoning-effort']
            if (model, effort) != (study_defaults['openai.model'], study_defaults['openai.reasoning-effort']):
                raise SystemExit('Study model/effort differs from the study release; no billing permitted.')
            if not args.study_level: parser.error('Paid V3 requires --study-level L1, L2 or L3')
            study_plan, study_ledger = study_allocation(root, os.environ.get('HRI_PAID_ALLOCATION'))
            if not os.environ.get('OPENAI_API_KEY'):
                parser.error('Study qualification requires OPENAI_API_KEY in this process')
            if (model, effort) != (study_plan['model'], study_plan['reasoningEffort']):
                raise SystemExit('Study model/effort differs from the priced paid plan; no billing permitted.')
        else:
            model = os.environ.get('OPENAI_MODEL') or provider_props.get('openai.model', '')
        if not key or key.startswith('${') or not re.fullmatch(r'[a-zA-Z0-9._:-]{1,128}', model):
            raise SystemExit('Paid core acceptance requires an API key and configured openai.model (or OPENAI_MODEL).')
        if repair and model != 'gpt-5.6-luna':
            raise SystemExit('Paid repair plan only prices gpt-5.6-luna; revise the budget before billing another model.')
        if commanding:
            plan=json.loads((root/commanding_plan).read_text(encoding='utf-8'))
            commanding_preflight.validate(plan,model)
            commanding_preflight.validate_audio(root)
            commanding_preflight.validate_ledger(root/commanding_ledger,plan,args.paid_core)
            commanding_preflight.available(key,plan)
    if args.paid_core == 'coordination':
        raise SystemExit('The committed-Speech Coordination harness is retired; use --paid-core repair-live.')
    props = {}
    local = root / args.database_properties
    if local.exists():
        for line in local.read_text(encoding='utf-8-sig').splitlines():
            if '=' in line and not line.lstrip().startswith('#'):
                key, value = line.split('=', 1)
                props[key.strip()] = value.strip()
    url = urlparse(os.environ.get('GPTLIVE_MYSQL_ADMIN_URL', props.get('spring.datasource.url', '')).removeprefix('jdbc:'))
    if url.hostname not in ('localhost', '127.0.0.1', '::1'):
        raise SystemExit('Local MySQL administration URL required; no remote database is permitted.')
    suffix = uuid.uuid4().hex[:10]
    schema, username, password = 'prometheus_gptlive_' + suffix, 'gptlive_' + suffix, secrets.token_hex(24)
    assert re.fullmatch(r'prometheus_gptlive_[0-9a-f]{10}', schema)
    assert re.fullmatch(r'gptlive_[0-9a-f]{10}', username)
    artifacts = root / 'target' / ('gptlive-acceptance-' + suffix)
    artifacts.mkdir(parents=True)
    if args.study:
        sources=[p for directory in ('src/main','src/test','tests/hri','tests/playwright') for p in (root/directory).rglob('*')
                 if p.is_file() and p.suffix in ('.java','.js','.mjs','.json','.html','.css')]
        sources += [study_defaults_file,root/'pom.xml',root/'tests/gptlive/run_acceptance.py',root/'playwright.config.mjs',
                    root/'tests/gptlive/study_budget.py',root/'tests/gptlive/paid_budget.py',root/'tests/gptlive/hosted_study.py',
                    root/'tests/gptlive/process_guard.py',root/'package-lock.json',root/'bin/study-web',root/'Procfile']
        sources += list((root/'tests/playwright').rglob('hri-*/**/*.png'))
        sources = [p for p in sources if p.is_file()]
        manifest={'schema':'hri-acceptance-v3','sourceRevision':subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip(),
                  'dirty':bool(subprocess.check_output(['git','status','--porcelain'],text=True).strip()),
                  'selection':{'java':args.java_tests,'browser':args.browser,'scenario':args.study_level,'paid':bool(args.paid_core),'camera':args.study_camera,'realModels':args.study_models,'integrated':args.study_acceptance,'package':args.study_package or args.study_acceptance,'capacitySeconds':args.study_capacity,'capacityWave':args.study_wave if args.study_capacity else None},
                  'files':{str(p.relative_to(root)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for p in sources},
                  'limits':{'dbPool':10,'scheduledTicks':False,'providerCalls':study_plan['maximumCalls'] if args.paid_core else 0,'providerTokens':study_plan['maximumTokens'] if args.paid_core else 0}}
        levels = [args.study_level] if args.study_level else ['L1','L2','L3']
        if args.study_package:levels=['L1']
        if args.study_capacity and not args.study_level:levels=[levels[i%3] for i in range(args.study_wave)]
        manifest['expectedCases'] = []
        if args.study_package or args.study_capacity or args.paid_core or args.browser and not (args.browser_grep or args.study_models):
            for level in levels:
                cases=['C1','C2','C3','C4']+([] if level=='L1' else ['S1'])
                manifest['expectedCases'].extend([level+'-'+e for e in ['COCKPIT',*cases]])
                if args.study_capacity or (args.study_camera or args.paid_core) and level=='L3':
                    manifest['expectedCases'].extend([level+'-PRIVATE-'+e for e in cases])
        if args.study_package:manifest['expectedCases']+=['L1-RESUME','L1-RECOVERY','L1-ERASURE']
        (artifacts/'manifest.json').write_text(json.dumps(manifest,indent=2),encoding='utf-8')
    elif args.embodiment:
        sources = [p for directory in ('src/main', 'src/test', 'tests/playwright', 'tests/js/embodiment')
                   for p in (root/directory).rglob('*')
                   if p.is_file() and p.suffix in ('.java', '.js', '.mjs', '.json', '.html', '.css')]
        sources += [root/'pom.xml', root/'tests/gptlive/run_acceptance.py', root/'playwright.config.mjs',
                    root/'tests/gptlive/embodiment_browser_smoke.mjs', root/'tests/gptlive/coordination_text_journey.mjs']
        manifest = {'schema': 'embodiment-acceptance-v1',
                    'sourceRevision': subprocess.check_output(['git','rev-parse','HEAD'], text=True).strip(),
                    'selection': {'java': args.java_tests, 'browser': args.browser,
                                  'scenario': args.coordination_scenario, 'paid': bool(args.paid_core)},
                    'files': {str(p.relative_to(root)).replace('\\','/'): hashlib.sha256(p.read_bytes()).hexdigest() for p in sources},
                    'limits': {'dbPool': 10, 'scheduledTicks': False,
                               'providerCalls': 24 if args.paid_core else 0, 'providerTokens': 200000 if args.paid_core else 0}}
        (artifacts/'manifest.json').write_text(json.dumps(manifest, indent=2), encoding='utf-8')
    if repair or commanding:
        sources = [p for directory in ('src/main/java', 'src/main/resources/public', 'src/test/java', 'tests/gptlive', 'tests/playwright')
                   for p in (root/directory).rglob('*')
                   if p.is_file() and p.suffix in ('.java', '.js', '.mjs', '.json', '.html', '.css', '.py')]
        manifest = {'schema': 'commanding-source-v1' if commanding else 'gptlivefix-source-v1',
                    'sourceRevision': subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip(),
                    'mode': args.paid_core,
                    'files': {str(p.relative_to(root)).replace('\\', '/'): hashlib.sha256(p.read_bytes()).hexdigest() for p in sources}}
        (artifacts/'source.json').write_text(json.dumps(manifest, indent=2), encoding='utf-8')
    (artifacts / 'escalation-cases.json').write_text(json.dumps(recovery_fixture, indent=2), encoding='utf-8')
    database = pymysql.connect(host=url.hostname, port=url.port or 3306,
        user=os.environ.get('GPTLIVE_MYSQL_ADMIN_USER', props.get('spring.datasource.username')),
        password=os.environ.get('GPTLIVE_MYSQL_ADMIN_PASSWORD', props.get('spring.datasource.password')), autocommit=True)
    created_schema = created_user = False
    app = None
    env = dict(os.environ)
    if args.study:
        # Prevent ambient profiles, credentials or route overrides from changing an isolated study.
        env = {k:v for k,v in env.items() if not k.upper().startswith(('SPRING_', 'OPENAI_', 'PROMETHEUS_', 'GPTLIVE_MYSQL_'))}
        env.update(PROMETHEUS_STUDY_COLLECTION_ENABLED='false', OPENAI_OPENAIVSAZUREOPENAI='openai')
    env.update(SPRING_DATASOURCE_URL=f'jdbc:mysql://{url.hostname}:{url.port or 3306}/{schema}',
        SPRING_DATASOURCE_USERNAME=username, SPRING_DATASOURCE_PASSWORD=password,
        SPRING_JPA_HIBERNATE_DDL_AUTO='update', OPENAI_KEY='offline-test', OPENAI_URL='http://127.0.0.1:9/no-provider',
        PROMETHEUS_SPEECH_URL='http://127.0.0.1:9/no-provider', PROMETHEUS_LIVE_SESSIONS_URL='http://127.0.0.1:9/no-provider',
        PROMETHEUS_RUNTIME_TICK_ENABLED='false', SERVER_SHUTDOWN='immediate', PROMETHEUS_ADMIN_TOKEN=secrets.token_hex(20),
        PROMETHEUS_STUDY_MAX_ACTIVE=str(args.study_wave) if args.study_capacity else '4' if args.study and args.paid_core else '0',
        PROMETHEUS_STUDY_WAVE=str(args.study_wave),
        PROMETHEUS_STUDY_SOLO_SCENARIO=args.study_level if solo_camera else '',
        PROMETHEUS_STUDY_SENSING='camera' if args.study_camera else 'simulation',
        SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE='10',
        PROMETHEUS_SKIP_WEBSERVER='true')
    env['PROMETHEUS_CLASSROOM_CAPACITY'] = 'true' if args.classroom_capacity else 'false'
    if args.study:
        env['PROMETHEUS_STUDY_SOURCE_REVISION'] = subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=root, text=True).strip()
        env['PROMETHEUS_STUDY_SOURCE_DIRTY'] = str(bool(subprocess.check_output(['git', 'status', '--porcelain'], cwd=root, text=True).strip())).lower()
    maven = ['mvnw.cmd'] if os.name == 'nt' else ['bash', './mvnw']
    # Isolate acceptance from IDE compilation and classes left by another branch.
    build_dir = artifacts/'build'
    maven.append('-Dprometheus.build.directory=' + str(build_dir))
    npm = 'npx.cmd' if os.name == 'nt' else 'npx'

    def run(command, name, child_env=None):
        with (artifacts / (name + '.log')).open('w', encoding='utf-8') as log:
            timeout = (study_plan['maximumSeconds'] if args.study else 390 if commanding else 420) if name == 'paid-journey' else (args.study_capacity + 600 if name == 'capacity' else 1800)
            code = run_owned(command, child_env if child_env is not None else env, log, timeout)
        print(f'{name}: exit {code}', flush=True)
        if code:
            raise SystemExit(code)

    def build_release():
        release = artifacts / 'release'
        run([*maven, '-Pstudy-release', '-Dprometheus.build.directory='+str(release), '-DskipTests', 'package'], 'package')
        jar = release / 'prometheus-0.0.1-SNAPSHOT.jar'
        prefix = 'BOOT-INF/classes/'
        with zipfile.ZipFile(jar) as archive:
            names = [n[len(prefix):] for n in archive.namelist() if n.startswith(prefix)]
            config = 'config/application.properties'
            if any('/fixtures/' in '/'+n or n.endswith(('.pem','.key','.p12','.jks')) or
                   (n != config and re.fullmatch(r'(?:config/)?[^/]+\.(?:properties|ya?ml)',n)) for n in names):
                raise RuntimeError('Study release contains local configuration or fixtures')
            defaults = archive.read(prefix+config)
            if defaults != study_defaults_file.read_bytes() or re.search(rb'(?i)key|token|password|jdbc:|https?://', defaults):
                raise RuntimeError('Unexpected study release defaults')
            if 'public/hri-study/index.html' not in names:
                raise RuntimeError('Study release lacks participant UI')
        metadata = {'sha256':hashlib.sha256(jar.read_bytes()).hexdigest(),
                    'defaultsSha256':hashlib.sha256(defaults).hexdigest(),
                    'localConfigurationExcluded':True,'fixtureClassesExcluded':True}
        return jar, metadata

    def start_release(jar, log):
        nonlocal app
        env.update(SPRING_CONFIG_LOCATION='classpath:/config/application.properties',
                   PROMETHEUS_LIVE_ENABLED='false', PROMETHEUS_STUDY_DEDICATED_WEB='true')
        app = subprocess.Popen(['java','-jar',str(jar)],env=env,stdout=log,stderr=subprocess.STDOUT,
                               creationflags=subprocess.CREATE_NO_WINDOW if os.name=='nt' else 0)
        for attempt in range(180):
            if app.poll() is not None:
                raise RuntimeError('Study release exited. Inspect app log.')
            try:
                with urlopen(env['PROMETHEUS_BASE_URL']+'/actuator/health',timeout=1) as response:
                    if json.load(response)['status']=='UP':
                        return
            except OSError:
                pass
            time.sleep(.5)
        raise RuntimeError('Study release health timeout')

    def stop():
        nonlocal app
        if app and app.poll() is None:
            if os.name == 'nt':
                # Some Windows Java launchers spawn a child JVM; terminate the owned tree
                # before the launcher exits, otherwise that child can outlive schema cleanup.
                subprocess.run(['taskkill', '/PID', str(app.pid), '/T', '/F'],
                    stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, creationflags=subprocess.CREATE_NO_WINDOW)
            else:
                app.terminate()
            try:
                app.wait(timeout=15)
            except subprocess.TimeoutExpired:
                app.kill()
                app.wait(timeout=5)
        app = None

    try:
        with database.cursor() as cursor:
            cursor.execute('CREATE DATABASE `' + schema + '` CHARACTER SET utf8mb4')
            created_schema = True
            cursor.execute('CREATE USER %s@%s IDENTIFIED BY %s', (username, 'localhost', password))
            created_user = True
            cursor.execute('GRANT ALL PRIVILEGES ON `' + schema + '`.* TO %s@%s', (username, 'localhost'))
        print('Disposable schema: ' + schema + '; artifacts: ' + str(artifacts), flush=True)
        if args.study_acceptance:
            run(['node','--test',*[str(p) for p in sorted((root/'tests/hri').glob('*.test.mjs'))]],'javascript')
        if args.java_tests != 'none':
            selection = [] if args.java_tests == 'all' else ['-Dtest=' + args.java_tests]
            test_started = time.time()
            # Every cached Spring context owns a pool. Bound aggregate local connections
            # for full-suite runs without changing any application's production pool size.
            run([*maven, '-q', '-Dspring.test.context.cache.maxSize=4', *selection, 'test'], 'java')
            if args.study:
                reports = [p for p in (build_dir / 'surefire-reports').glob('TEST-*.xml') if p.stat().st_mtime >= test_started]
                totals = dict.fromkeys(('tests', 'failures', 'errors', 'skipped'), 0)
                for report in reports:
                    suite = ET.parse(report).getroot()
                    for key in totals:
                        totals[key] += int(suite.attrib.get(key, 0))
                    shutil.copy2(report, artifacts / report.name)
                if args.java_tests=='Study*Test,CareGame*Test,Arena*Test':
                    expected={p.stem for p in (root/'src/test/java').rglob('*Test.java') if p.stem.startswith(('Study','CareGame','Arena'))}
                    manifest['javaSuites']=sorted(expected)
                    actual={ET.parse(p).getroot().attrib['name'].split('.')[-1] for p in reports}
                    if actual!=expected:raise SystemExit('Integrated Java selection mismatch: '+str(expected ^ actual))
                (artifacts / 'study-tests.json').write_text(json.dumps(totals, indent=2), encoding='utf-8')
                if not totals['tests'] or any(totals[k] for k in ('failures', 'errors', 'skipped')):
                    raise SystemExit('Study acceptance requires nonempty passing tests without skipped cases')
            if args.classroom_capacity:
                capacity = root / 'target/classroom-capacity-report.json'
                if not capacity.exists():
                    raise SystemExit('Capacity measurement did not produce a report; skipped tests are not acceptance.')
                measured = json.loads(capacity.read_text(encoding='utf-8'))
                if measured.get('schema') != schema or not measured.get('functionalAcceptance'):
                    raise SystemExit('Capacity measurement lacks passing evidence for this owned schema.')
                print('Capacity numeric headroom: ' + ('PASS' if measured.get('numericHeadroomMet') else 'FAIL')
                      + '; classroom readiness: ' + str(measured.get('classroomReady')), flush=True)
        if args.paid_core:
            key = os.environ.get('OPENAI_API_KEY') or provider_props.get('openai.key')
            env.update(OPENAI_KEY=key.removeprefix('Bearer '), OPENAI_API_KEY=key.removeprefix('Bearer '),
                OPENAI_MODEL=model,
                OPENAI_OPENAIVSAZUREOPENAI='openai', OPENAI_URL='https://api.openai.com/v1/chat/completions',
                PROMETHEUS_SPEECH_URL='https://api.openai.com/v1/audio/speech',
                PROMETHEUS_LIVE_SESSIONS_URL='https://api.openai.com/v1/live/sessions',
                PROMETHEUS_LIVE_ENABLED='true', PROMETHEUS_LIVE_REQUEST_TIMEOUT_MS='30000')
            if args.study:
                env.update(PROMETHEUS_LIVE_ENABLED='false', PROMETHEUS_PROVIDER_MAX_REQUESTS=str(study_plan['maximumCalls']),
                    PROMETHEUS_PROVIDER_MAX_TOKENS=str(study_plan['maximumTokens']), PROMETHEUS_PROVIDER_MAX_SESSIONS='0',
                    OPENAI_MAX_COMPLETION_TOKENS='2048', OPENAI_REQUEST_TIMEOUT_MS='30000')
                env['OPENAI_REASONINGEFFORT'] = effort
                env['PROMETHEUS_PROVIDER_STUDY_BOUNDED']='true'
                env['PROMETHEUS_PROVIDER_MAX_SPEECH_CALLS']='0'
                env['PROMETHEUS_STUDY_LEVEL']=args.study_level
                for purpose in ('BEHAVIOUR', 'NONVERBAL', 'DECISION', 'EXTRACTION', 'SUMMARY'):
                    env['OPENAI_ROUTES_' + purpose + '_MODEL'] = model
                    env['OPENAI_ROUTES_' + purpose + '_REASONINGEFFORT'] = effort
                    env['OPENAI_ROUTES_' + purpose + '_MAX_COMPLETION_TOKENS']='2048'
            elif args.embodiment:
                env.update(PROMETHEUS_LIVE_ENABLED='false', PROMETHEUS_PROVIDER_MAX_REQUESTS='24',
                    PROMETHEUS_PROVIDER_MAX_TOKENS='200000', PROMETHEUS_PROVIDER_MAX_SESSIONS='0',
                    OPENAI_MAX_COMPLETION_TOKENS='2048', OPENAI_REQUEST_TIMEOUT_MS='30000')
            if escalation:
                env.update(PROMETHEUS_PROVIDER_MAX_REQUESTS='24', PROMETHEUS_PROVIDER_MAX_TOKENS='200000',
                    PROMETHEUS_PROVIDER_MAX_SESSIONS='1', PROMETHEUS_LIVE_SESSION_LIFETIME_SECONDS='360',
                    OPENAI_MAX_COMPLETION_TOKENS='2048', OPENAI_REQUEST_TIMEOUT_MS='30000')
                for purpose in ('BEHAVIOUR', 'NONVERBAL', 'DECISION', 'EXTRACTION', 'SUMMARY'):
                    env['OPENAI_ROUTES_' + purpose + '_MAX_COMPLETION_TOKENS'] = '2048'
            if repair or commanding:
                plan = json.loads((root/(commanding_plan if commanding else 'tests/gptlive/gptlivefix-paid-plan.json')).read_text(encoding='utf-8'))
                env.update(PROMETHEUS_PROVIDER_MAX_REQUESTS='36', PROMETHEUS_PROVIDER_MAX_TOKENS='250000',
                    PROMETHEUS_PROVIDER_MAX_SESSIONS='1', PROMETHEUS_LIVE_SESSION_LIFETIME_SECONDS='360',
                    OPENAI_MAX_COMPLETION_TOKENS='2048', OPENAI_REQUEST_TIMEOUT_MS='30000',
                    PROMETHEUS_SPEECH_MODEL='gpt-4o-mini-tts', PROMETHEUS_LIVE_MODEL='gpt-live-1')
                env['PROMETHEUS_PROVIDER_MAX_SPEECH_CALLS'] = '12' if args.paid_core == 'repair-continuous' else '0'
                if args.paid_core == 'repair-text':
                    env['PROMETHEUS_PROVIDER_MAX_SESSIONS'] = '0'
                for purpose in ('BEHAVIOUR', 'NONVERBAL', 'DECISION', 'EXTRACTION', 'SUMMARY'):
                    env['OPENAI_ROUTES_' + purpose + '_MODEL'] = model
                    env['OPENAI_ROUTES_' + purpose + '_MAX_COMPLETION_TOKENS'] = '2048'
                    env['OPENAI_ROUTES_' + purpose + '_TIMEOUT_MS'] = '30000'
            run([*maven, '-q', '-DskipTests', 'test-compile', 'dependency:build-classpath',
                '-Dmdep.outputFile=' + str(artifacts / 'classpath.txt')], 'compile')
            fixture_root = artifacts / 'provider-classes'
            fixtures = fixture_root / 'fixtures' / 'provider'
            fixtures.mkdir(parents=True)
            for source in (build_dir / 'test-classes/fixtures/provider').glob('*.class'):
                shutil.copy2(source, fixtures / source.name)
            classpath = os.pathsep.join([str(build_dir / 'classes'), str(fixture_root), (artifacts / 'classpath.txt').read_text().strip()])
            env['PROMETHEUS_PROVIDER_ARTIFACT'] = str(artifacts / 'provider.jsonl')
            if repair or commanding:
                ledger = root/(commanding_ledger if commanding else 'target/gptlivefix-paid-budget.json')
                if commanding: commanding_preflight.validate_ledger(ledger,plan,args.paid_core)
                reservation = reserve(ledger, plan, args.paid_core, artifacts)
                (artifacts/'paid-plan.json').write_text(json.dumps(plan, indent=2), encoding='utf-8')
                env['PROMETHEUS_COMMANDING_BUDGET_LEDGER' if commanding else 'PROMETHEUS_REPAIR_BUDGET_LEDGER'] = str(ledger)
                if commanding: env['PROMETHEUS_COMMANDING_PAID_PLAN'] = str(artifacts/'paid-plan.json')
                print('Paid '+('commanding' if commanding else 'repair')+' cumulative reserved ceiling: $' + str(reservation['reservedUsd']), flush=True)
            if args.study:
                reservation=reserve(study_ledger,study_plan,args.study_level,artifacts)
                (artifacts/'paid-plan.json').write_text(json.dumps(study_plan,indent=2),encoding='utf-8')
                env['HRI_PAID_ALLOCATION']=study_plan['allocation']
                (artifacts/'reservation.json').write_text(json.dumps(dict(allocation=study_plan['allocation'],
                    mode=args.study_level, materials=study_plan['materialsVersion'],
                    remainingSeconds=study_plan['maximumSeconds'], reservedUsd=reservation['attempts'][-1]['reservedUsd'])),encoding='utf-8')
                print('Study cumulative reserved ceiling: $'+str(reservation['reservedUsd']),flush=True)
            with socket.socket() as port_socket:
                port_socket.bind(('127.0.0.1', 0))
                port = port_socket.getsockname()[1]
            env.update(SERVER_ADDRESS='127.0.0.1', SERVER_PORT=str(port), PROMETHEUS_BASE_URL=f'http://127.0.0.1:{port}')
            with (artifacts / 'app-paid.log').open('w', encoding='utf-8') as log:
                app = subprocess.Popen(['java', '-cp', classpath, 'fixtures.provider.ProviderCaptureApplication'], env=env,
                    stdout=log, stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW if os.name == 'nt' else 0)
                for attempt in range(180):
                    if app.poll() is not None:
                        raise RuntimeError('Isolated real-provider app exited; inspect artifact log.')
                    try:
                        with urlopen(env['PROMETHEUS_BASE_URL'] + '/valerian/', timeout=1) as response:
                            if response.status == 200:
                                break
                    except Exception:
                        time.sleep(0.5)
                else:
                    raise RuntimeError('Isolated real-provider app startup timed out.')
                journey = 'coordination_text_journey.mjs' if args.paid_core == 'coordination-text' else 'core_backend_journey.mjs'
                if repair:
                    journey = 'gptlivefix_journey.mjs'
                if commanding:
                    journey = 'commanding_journey.mjs'
                journey_path = 'tests/hri/provider_journey.mjs' if args.study else 'tests/gptlive/' + journey
                if args.embodiment:
                    env['PROMETHEUS_EMBODIMENT_SMOKE'] = 'true'
                run(['node', journey_path, '--allow-paid-provider', str(artifacts / 'journey.json'),
                    '--agent=' + args.paid_core, '--scenario=' + args.coordination_scenario], 'paid-journey')
                if args.study:
                    trace=[json.loads(line) for line in (artifacts/'provider.jsonl').read_text(encoding='utf-8').splitlines()]
                    if not trace or any('failureType' in c or 'PRIVATE_' in json.dumps(c) for c in trace):
                        raise RuntimeError('Study provider evidence missing, failed or contains private markers')
                    spans=[span for c in trace for span in c['timing']['spans'] if span.get('promptTokens')]
                    result=json.loads((artifacts/'journey.json').read_text(encoding='utf-8'))
                    if not result['passed'] or result['completedCases'] != manifest['expectedCases'] or result['audioViolations']:
                        raise RuntimeError('Incomplete study journey')
                    if (not spans or len(trace)>study_plan['maximumCalls'] or trace[-1]['cumulativeTokens']>study_plan['maximumTokens']
                            or any(not any(s.get('promptTokens') for s in c['timing']['spans']) for c in trace)
                            or any(s.get('model')!=model or s.get('effort')!=effort for s in spans)):
                        raise RuntimeError('Incomplete or unexpected provider use. Reconcile before continuing.')
                    if (artifacts/'speech-provider.jsonl').exists():raise RuntimeError('Speech disabled for study qualification')
                    cost=sum(s.get('promptTokens',0)*study_plan['inputUsdPerMillion']+s.get('completionTokens',0)*study_plan['outputUsdPerMillion'] for s in spans)/1000000
                    if cost>study_plan['reserveUsdPerAttempt']:raise RuntimeError('Usage exceeded the reservation')
                stop()
        if args.browser or args.study_capacity:
            run([*maven, '-q', '-DskipTests', 'test-compile', 'dependency:build-classpath',
                '-Dmdep.outputFile=' + str(artifacts / 'classpath.txt')], 'compile')
            # Isolate just the explicit fixtures; unrelated test controllers never enter component scanning.
            fixtures = artifacts / 'fixture-classes' / 'fixtures' / 'gptlive'
            fixtures.mkdir(parents=True)
            for source in (build_dir / 'test-classes/fixtures/gptlive').glob('*.class'):
                shutil.copy2(source, fixtures / source.name)
            classpath = os.pathsep.join([str(build_dir / 'classes'), str(artifacts / 'fixture-classes'),
                (artifacts / 'classpath.txt').read_text().strip()])
            for enabled in (('true', 'false') if args.browser_mode == 'both' and not args.study_capacity else ('true',) if args.browser_mode == 'enabled' else ('false',)):
                with socket.socket() as port_socket:
                    port_socket.bind(('127.0.0.1', 0))
                    port = port_socket.getsockname()[1]
                env.update(SERVER_ADDRESS='127.0.0.1', SERVER_PORT=str(port), PROMETHEUS_BASE_URL=f'http://127.0.0.1:{port}',
                    PROMETHEUS_LIVE_ENABLED=enabled, PROMETHEUS_LIVE_EXPECT_ENABLED=enabled)
                with (artifacts / ('app-' + enabled + '.log')).open('w', encoding='utf-8') as log:
                    app = subprocess.Popen(['java', '-cp', classpath, 'fixtures.gptlive.LiveSmokeApplication',
                        '--prometheus.core.social-space.reception=true'], env=env,
                        stdout=log, stderr=subprocess.STDOUT, creationflags=subprocess.CREATE_NO_WINDOW if os.name == 'nt' else 0)
                    for attempt in range(180):
                        if app.poll() is not None:
                            raise RuntimeError('Isolated app exited; inspect artifact log.')
                        try:
                            with urlopen(env['PROMETHEUS_BASE_URL'] + '/valerian/', timeout=1) as response:
                                if response.status == 200:
                                    break
                        except Exception:
                            time.sleep(0.5)
                    else:
                        raise RuntimeError('Isolated app startup timed out.')
                    if args.study_capacity:
                        with database.cursor() as cursor:
                            cursor.execute('SELECT max_questions,max_updates,max_connections,max_user_connections FROM mysql.user WHERE User=%s AND Host=%s',(username,'localhost'))
                            account=cursor.fetchone()
                            cursor.execute('SELECT @@max_connections,@@max_user_connections');server=cursor.fetchone()
                        (artifacts/'local-quotas.json').write_text(json.dumps({'account':dict(zip(['queriesPerHour','updatesPerHour','connectionsPerHour','concurrentConnections'],account)),
                            'server':dict(zip(['maxConnections','maxUserConnections'],server)), 'zeroMeansUnlimited':True,'referenceHostingQueriesPerHour':36000,'requiredHeadroom':.2}),encoding='utf-8')
                        run(['node','tests/hri/capacity.mjs',str(artifacts),str(args.study_capacity)],'capacity')
                        stop()
                        jar, metadata = build_release()
                        (artifacts/'capacity-package.json').write_text(json.dumps(metadata),encoding='utf-8')
                        env['SPRING_JPA_HIBERNATE_DDL_AUTO']='validate'
                        start_release(jar, log)
                        run(['node','tests/hri/capacity.mjs',str(artifacts),'--recover'],'capacity-recovery')
                        stop();continue
                    specs = ['tests/playwright/valerian-instance-labels.spec.mjs', 'tests/playwright/valerian-commanding.spec.mjs', 'tests/playwright/valerian-gptlive-smoke.spec.mjs', 'tests/playwright/valerian-gptlive-native.spec.mjs', 'tests/playwright/valerian-continuous-smoke.spec.mjs', 'tests/playwright/valerian-state-view.spec.mjs',
                        'tests/playwright/valerian-state-graph.spec.mjs']
                    if enabled == 'true':
                        specs += ['tests/playwright/valerian-gptlive.spec.mjs']
                        if not args.live_only:
                            specs += ['tests/playwright/valerian-lifecycle.spec.mjs', 'tests/playwright/valerian-transcription.spec.mjs',
                                'tests/playwright/valerian-column-expansion.spec.mjs', 'tests/playwright/valerian-classroom-smoke.spec.mjs']
                    if args.study:
                        specs = ['tests/playwright/hri-camera-models.spec.mjs' if args.study_models else 'tests/playwright/hri-camera.spec.mjs' if args.study_camera else 'tests/playwright/hri-study.spec.mjs']
                        env['PLAYWRIGHT_JSON_OUTPUT_FILE'] = str(artifacts / 'study-browser.json')
                    elif args.embodiment:
                        specs = ['tests/playwright/valerian-embodiment.spec.mjs', 'tests/playwright/valerian-lifecycle.spec.mjs',
                            'tests/playwright/valerian-transcription.spec.mjs', 'tests/playwright/valerian-column-expansion.spec.mjs']
                    run([npm, 'playwright', 'test', '--config=playwright.config.mjs', *specs,
                        *(['--reporter=list,json'] if args.study else []),
                        *(['--update-snapshots'] if args.update_study_snapshots else []),
                        '--output=' + str(artifacts / ('browser-' + enabled)),
                        *(['--grep', args.browser_grep or args.study_level] if args.browser_grep or args.study_level else [])], 'browser-' + enabled)
                    if args.study:
                        stats = json.loads((artifacts / 'study-browser.json').read_text(encoding='utf-8'))['stats']
                        manifest['browserCounts']=stats
                        if not (args.browser_grep or args.study_level or args.study_models):
                            expected=10 if args.study_camera else 16
                            if stats['expected']!=expected:raise SystemExit('Unexpected study browser count: '+str(stats))
                        if not stats['expected'] or stats['unexpected'] or stats['skipped'] or stats['flaky']:
                            raise SystemExit('Study browser acceptance requires passing selected cases without skips or retries')
                    stop()
        if args.study_acceptance:
            # Independent schemas prevent Java interruption fixtures from entering browser jobs.
            run(['node','tests/hri/rehearse-analysis.mjs'],'rehearse-analysis')
            manifest['children']={}
            for name, flags in [('cockpit',['--study','--browser','--java-tests','none']),
                                ('camera',['--study','--study-camera','--browser','--java-tests','none']),
                                ('release-check',['--study-package'])]:
                run([sys.executable,__file__,*flags,'--database-properties',str(local)],name,os.environ.copy())
                child_log=(artifacts/(name+'.log')).read_text(encoding='utf-8',errors='replace')
                match=re.search(r'Disposable schema: prometheus_gptlive_([0-9a-f]{10});',child_log)
                if not match or 'disposable schema/account removed' not in child_log:
                    raise SystemExit('Missing child cleanup evidence for '+name)
                child=root/'target'/('gptlive-acceptance-'+match[1])
                proof=json.loads((child/'manifest.json').read_text(encoding='utf-8'))
                if proof['files']!=manifest['files'] or proof['sourceChangedDuringRun'] or proof['selection']['paid']:
                    raise SystemExit('Study source or provider selection changed in '+name)
                manifest['children'][name]=child.name
        if args.study_package:
            jar, metadata = build_release()
            with socket.socket() as listener, socket.socket() as stub:
                listener.bind(('127.0.0.1',0))
                stub.bind(('127.0.0.1',0))
                port = str(listener.getsockname()[1])
                env.update(SERVER_ADDRESS='127.0.0.1', SERVER_PORT=port, PROMETHEUS_BASE_URL='http://127.0.0.1:'+port,
                           PROMETHEUS_STUDY_QUALIFICATION='true', PROMETHEUS_STUDY_MAX_ACTIVE='4', OPENAI_URL=f'http://127.0.0.1:{stub.getsockname()[1]}/v1/chat/completions')
            with (artifacts/'app-package.log').open('w', encoding='utf-8') as log:
                for mode in ('journey','resume','recover'):
                    start_release(jar, log)
                    run(['node','tests/hri/package.mjs',str(artifacts),mode], 'package-'+mode)
                    stop()
                    env['SPRING_JPA_HIBERNATE_DDL_AUTO']='validate'
            run(['node','tests/hri/analyze.mjs',str(artifacts/'package-dataset.json'),str(artifacts/'analysis.json')],'analysis')
            (artifacts/'package.json').write_text(json.dumps({**metadata,'passed':True,'databaseHealth':'UP',
                'provider':'LOOPBACK_STUB','recovered':True},indent=2), encoding='utf-8')
    finally:
        stop()
        if args.study and args.paid_core and (artifacts/'provider.jsonl').exists():
            calls=[json.loads(line) for line in (artifacts/'provider.jsonl').read_text(encoding='utf-8').splitlines()]
            spans=[span for call in calls for span in call.get('timing',{}).get('spans',[]) if span.get('promptTokens')]
            usage={key:sum(span.get(key,0) for span in spans) for key in ('promptTokens','completionTokens')}
            cost=(usage['promptTokens']*study_plan['inputUsdPerMillion']+usage['completionTokens']*study_plan['outputUsdPerMillion'])/1000000
            (artifacts/'study-provider.json').write_text(json.dumps(dict(model=model,effort=effort,calls=len(calls),usage=usage,
                failedCalls=sum('failureType' in c for c in calls),uncachedCostEstimateUsd=cost,
                usageMissingCalls=sum(not any(s.get('promptTokens') for s in c.get('timing',{}).get('spans',[])) for c in calls),
                reservedUsd=study_plan['reserveUsdPerAttempt'],routes=spans),indent=2),encoding='utf-8')
        if args.study or args.embodiment or commanding:
            final_hashes = {str(p.relative_to(root)).replace('\\','/'): hashlib.sha256(p.read_bytes()).hexdigest() for p in sources if p.exists()}
            manifest['filesAtEnd'] = final_hashes
            manifest['sourceChangedDuringRun'] = [name for name, value in manifest['files'].items() if final_hashes.get(name) != value]
            (artifacts/('source.json' if commanding else 'manifest.json')).write_text(json.dumps(manifest, indent=2), encoding='utf-8')
        capacity_report = root / 'target/classroom-capacity-report.json'
        if args.classroom_capacity and capacity_report.exists():
            try:
                if json.loads(capacity_report.read_text(encoding='utf-8')).get('schema') == schema:
                    shutil.copy2(capacity_report, artifacts / capacity_report.name)
            except (ValueError, OSError):
                print('Capacity report could not be retained; inspect the Java log.', flush=True)
        with database.cursor() as cursor:
            if created_schema:
                cursor.execute('DROP DATABASE `' + schema + '`')
            if created_user:
                cursor.execute('DROP USER %s@%s', (username, 'localhost'))
        database.close()
        print('Owned app stopped; disposable schema/account removed.', flush=True)


if __name__ == '__main__':
    main()
