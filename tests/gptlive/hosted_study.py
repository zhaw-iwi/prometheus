"""Explicit, invitation-bound V2 qualification on the approved Heroku app."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import time
from paid_budget import reserve
from study_budget import study_allocation


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--allow-paid-hosted', choices=('arena', 'diagnostic', 'wave'), required=True)
    parser.add_argument('directory', type=Path)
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
    release = config.get('HEROKU_BUILD_COMMIT')
    corrected = release == '359720378a9b1ba4bfc21e0e69cfaad7da3f01a1'
    if corrected:
        if profile == 'diagnostic' or os.environ.get('HRI_SYNC_TEST_BROWSER'):
            parser.error('The camera fix requires unadjusted browser clocks and a smoke or sustained run')
        mode = 'clock-wave' if profile == 'wave' else 'clock-smoke'
    elif release == 'b2dee9f83a817f56402141af5240a68b48e59062':
        mode = 'hosted-wave' if profile == 'wave' else 'hosted-arena'
    else:
        parser.error('Unreviewed study release')
    expected = {
        'HEROKU_APP_NAME': 'coordination',
        'PROMETHEUS_STUDY_DEDICATEDWEB': 'true',
        'STUDY_REHEARSAL': 'false',
        'PROMETHEUS_STUDY_COLLECTION_ENABLED': 'false',
        'PROMETHEUS_STUDY_MAX_ACTIVE': '4',
        'PROMETHEUS_LIVE_ENABLED': 'false',
        'PROMETHEUS_RUNTIME_TICK_ENABLED': 'false',
        'PROMETHEUS_ADMIN_TOKEN': os.environ['PROMETHEUS_ADMIN_TOKEN'],
        'OPENAI_MODEL': plan['model'],
        'OPENAI_REASONINGEFFORT': plan['reasoningEffort'],
        'OPENAI_MAX_COMPLETION_TOKENS': str(plan['maximumOutputTokensPerCall']),
    }
    if any(config.get(k) != v for k, v in expected.items()) or any(k.startswith('OPENAI_ROUTES_') for k in config):
        parser.error('Unexpected deployment, credentials, model or admission settings')
    directory.mkdir(mode=0o700, exist_ok=False)
    history = reserve(ledger, plan, mode, directory)
    (directory / 'reservation.json').write_text(json.dumps(dict(
        allocation=plan['allocation'], test=profile, release=config['HEROKU_RELEASE_VERSION'], mode=mode,
        build=config['HEROKU_BUILD_COMMIT'], reservedUsd=history['attempts'][-1]['reservedUsd'],
        cumulativeUsd=history['reservedUsd'], timestamp=time.time())), encoding='utf-8')
    result = subprocess.run(['node', 'tests/hri/hosted.mjs', profile, str(directory)],
                            cwd=root, timeout=2300 if profile == 'wave' else 660)
    raise SystemExit(result.returncode)


if __name__ == '__main__':
    main()
