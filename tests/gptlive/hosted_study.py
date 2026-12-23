"""Explicit, invitation-bound V3 qualification on the approved Heroku app."""
import argparse
import re
import json
import os
from pathlib import Path
import subprocess
import time
from paid_budget import reserve
from study_budget import study_allocation



def check_release(config, plan, env, head, profile, build, release):
    """Fail before any reservation or synthetic invitation if the reviewed target has drifted."""
    mode = 'hosted-' + profile
    if (mode not in plan.get('maximumAttemptsByMode', {}) or not plan.get('authorization')
            or not re.fullmatch('[0-9a-f]{40}', head) or build != head
            or not re.fullmatch(r'v[0-9]+', release) or env.get('HRI_SYNC_TEST_BROWSER')
            or not env.get('PROMETHEUS_ADMIN_TOKEN') or not config.get('OPENAI_KEY')):
        raise ValueError('Missing hosted authority, model or matching release')
    expected = {
        'HEROKU_APP_NAME': 'coordination',
        'HEROKU_BUILD_COMMIT': head,
        'HEROKU_RELEASE_VERSION': release,
        'PROMETHEUS_STUDY_DEDICATEDWEB': 'true',
        'STUDY_REHEARSAL': 'false',
        'PROMETHEUS_STUDY_QUALIFICATION': 'true',
        'PROMETHEUS_STUDY_SCHEMA': 'coordination_hri2027_v3',
        'PROMETHEUS_STUDY_SENSING': 'camera',
        'PROMETHEUS_STUDY_COLLECTION_ENABLED': 'false',
        'PROMETHEUS_STUDY_COLLECTION_MODE': 'CLOSED',
        'PROMETHEUS_STUDY_MAX_ACTIVE': '4',
        'PROMETHEUS_LIVE_ENABLED': 'false',
        'PROMETHEUS_RUNTIME_TICK_ENABLED': 'false',
        'SPRING_JPA_HIBERNATE_DDL_AUTO': 'validate',
        'PROMETHEUS_ADMIN_TOKEN': env['PROMETHEUS_ADMIN_TOKEN'],
        'OPENAI_MODEL': plan['model'],
        'OPENAI_REASONINGEFFORT': plan['reasoningEffort'],
        'OPENAI_MAX_COMPLETION_TOKENS': str(plan['maximumOutputTokensPerCall']),
    }
    url = config.get('JAWSDB_URL','')
    if (not url.startswith('mysql://') or url.split('?')[0].endswith('/coordination_hri2027_v3')
            or any(config.get(k) != v for k,v in expected.items())
            or any(k.startswith('OPENAI_ROUTES_') for k in config)
            or config.get('OPENAI_URL', 'https://api.openai.com/v1/chat/completions') != 'https://api.openai.com/v1/chat/completions'
            or config.get('OPENAI_OPENAIVSAZUREOPENAI', '').lower() != 'openai'):
        raise ValueError('Unexpected deployment, database, credentials, model or admission settings')
    return mode


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--allow-paid-hosted', choices=('arena', 'diagnostic', 'wave'), required=True)
    parser.add_argument('directory', type=Path)
    parser.add_argument('--reviewed-build', required=True)
    parser.add_argument('--reviewed-release', required=True)
    args = parser.parse_args()
    profile = args.allow_paid_hosted
    directory = args.directory.resolve()
    root = Path(__file__).resolve().parents[2]
    base = 'https://coordination-04ee437b1a57.herokuapp.com'
    plan, ledger = study_allocation(root, os.environ.get('HRI_PAID_ALLOCATION'))
    if (directory.is_relative_to(root) or not os.environ.get('PROMETHEUS_ADMIN_TOKEN')
            or os.environ.get('PROMETHEUS_BASE_URL') != base):
        parser.error('Provide restricted storage outside Git and the approved study operator environment')
    config = json.loads(subprocess.check_output(
        ['heroku.cmd' if os.name == 'nt' else 'heroku', 'config', '--json', '--app', 'coordination'], timeout=30))
    head = subprocess.check_output(['git','rev-parse','HEAD'],cwd=root,text=True).strip()
    if subprocess.check_output(['git','status','--porcelain'],cwd=root).strip():
        parser.error('Require a clean reviewed build')
    try:
        mode = check_release(config, plan, os.environ, head, profile, args.reviewed_build, args.reviewed_release)
    except ValueError as e:
        parser.error(str(e))
    directory.mkdir(mode=0o700, exist_ok=False)
    history = reserve(ledger, plan, mode, directory)
    (directory / 'reservation.json').write_text(json.dumps(dict(
        allocation=plan['allocation'], test=profile, materials=plan['materialsVersion'], release=config['HEROKU_RELEASE_VERSION'], mode=mode,
        build=config['HEROKU_BUILD_COMMIT'], reservedUsd=history['attempts'][-1]['reservedUsd'],
        cumulativeUsd=history['reservedUsd'], timestamp=time.time())), encoding='utf-8')
    result = subprocess.run(['node', 'tests/hri/hosted.mjs', profile, str(directory)],
                            cwd=root, timeout=2300 if profile == 'wave' else 660)
    raise SystemExit(result.returncode)


if __name__ == '__main__':
    main()
