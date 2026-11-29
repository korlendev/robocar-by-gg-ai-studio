import test from 'node:test';
import assert from 'node:assert/strict';
import { TRANSLATIONS } from './translations';

test('Vietnamese and English translation dictionaries share identical keys and non-empty strings', () => {
  const viSections = Object.keys(TRANSLATIONS.vi) as Array<keyof typeof TRANSLATIONS.vi>;
  const enSections = Object.keys(TRANSLATIONS.en) as Array<keyof typeof TRANSLATIONS.en>;
  assert.deepEqual(viSections.sort(), enSections.sort());

  for (const section of viSections) {
    const viKeys = Object.keys(TRANSLATIONS.vi[section]);
    const enKeys = Object.keys(TRANSLATIONS.en[section]);
    assert.deepEqual(viKeys.sort(), enKeys.sort());

    for (const key of viKeys) {
      const viVal = (TRANSLATIONS.vi[section] as Record<string, string>)[key];
      const enVal = (TRANSLATIONS.en[section] as Record<string, string>)[key];
      assert.ok(viVal.trim().length > 0, `Empty vi string at ${section}.${key}`);
      assert.ok(enVal.trim().length > 0, `Empty en string at ${section}.${key}`);
    }
  }
});
