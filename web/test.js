// Node test for the web room cipher (run by the Pages workflow and locally).
const assert = require('assert');
global.window = global;
require('./room.js');
const { generateCode, normalizeCode, prettyCode, RoomCipher } = global.WMTWebRoom;
(async () => {
  const code = generateCode();
  assert.strictEqual(code.length, 8);
  assert.ok(/^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$/.test(code));
  assert.strictEqual(normalizeCode('abcd-2345'), 'ABCD2345');
  assert.strictEqual(prettyCode('ABCD2345'), 'ABCD-2345');
  const cipher = new RoomCipher('ABCD2345');
  const plain = JSON.stringify({ t: 'chat', from: 'web', text: 'سلام hello 123' });
  const enc = await cipher.encrypt(plain);
  assert.ok(!enc.includes('='));
  assert.strictEqual(await cipher.decrypt(enc), plain);
  assert.notStrictEqual(await cipher.encrypt(plain), enc);
  assert.strictEqual(await new RoomCipher('ABCD2346').decrypt(enc), null);
  await cipher.ready;
  assert.strictEqual(cipher.topic, 'hampardeh/v1/' + require('crypto').createHash('sha256').update('topic|ABCD2345').digest('hex').slice(0, 16));
  require('./ai.js');
  assert.strictEqual(global.WMTWebAI.MOVIES.length, 60);
  const recs = global.WMTWebAI.recommend(new Set(['animation', 'family']), new Set(['animation', 'comedy']), []);
  assert.ok(recs.length > 0);
  assert.deepStrictEqual(global.WMTWebAI.matchLikedIds('Inception, Friends'), [1, 45]);
  console.log('web tests passed');
})().catch((e) => { console.error(e); process.exit(1); });
