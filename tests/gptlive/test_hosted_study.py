"""Hosted preflight using invented values only. No remote calls."""
import unittest

from hosted_study import check_release


class TargetTest(unittest.TestCase):
    def test_only_the_reviewed_closed_release_can_reach_reservation(self):
        head = 'a'*40
        env = {'PROMETHEUS_ADMIN_TOKEN':'synthetic'}
        url = 'mysql://example.invalid/synthetic'
        plan = dict(model='gpt-6-luna', reasoningEffort='none', maximumOutputTokensPerCall=2048,
                    maximumAttemptsByMode={'hosted-arena':1}, authorization='invented')
        config = dict(HEROKU_APP_NAME='coordination', HEROKU_BUILD_COMMIT=head, HEROKU_RELEASE_VERSION='v100',
                      PROMETHEUS_STUDY_DEDICATEDWEB='true', STUDY_REHEARSAL='false', PROMETHEUS_STUDY_QUALIFICATION='true', PROMETHEUS_STUDY_SCHEMA='coordination_hri2027_v3',
                      PROMETHEUS_STUDY_SENSING='camera', OPENAI_OPENAIVSAZUREOPENAI='openai', PROMETHEUS_LIVE_ENABLED='false',
                      PROMETHEUS_STUDY_COLLECTION_ENABLED='false', PROMETHEUS_STUDY_COLLECTION_MODE='CLOSED',
                      PROMETHEUS_STUDY_MAX_ACTIVE='4', PROMETHEUS_RUNTIME_TICK_ENABLED='false',
                      SPRING_JPA_HIBERNATE_DDL_AUTO='validate', JAWSDB_URL=url, OPENAI_KEY='synthetic',
                      OPENAI_MODEL=plan['model'], OPENAI_REASONINGEFFORT='none', OPENAI_MAX_COMPLETION_TOKENS='2048', **env)
        self.assertEqual('hosted-arena', check_release(config, plan, env, head, 'arena', head, 'v100'))
        for key in config:
            changed = config.copy()
            del changed[key]
            with self.subTest(key=key), self.assertRaises(ValueError):
                check_release(changed, plan, env, head, 'arena', head, 'v100')
        for key in ('OPENAI_URL','OPENAI_ROUTES_DECISION_MODEL','JAWSDB_URL','PROMETHEUS_STUDY_COLLECTION_MODE'):
            with self.assertRaises(ValueError):
                check_release({**config, key:'another'}, plan, env, head, 'arena', head, 'v100')
        with self.assertRaises(ValueError):
            check_release(config, plan, env, head, 'wave', head, 'v100')
        with self.assertRaises(ValueError):
            check_release(config, plan, {**env, 'HRI_SYNC_TEST_BROWSER':'1'}, head, 'arena', head, 'v100')
        with self.assertRaises(ValueError):
            check_release(config, plan, env, 'b'*40, 'arena', head, 'v100')
