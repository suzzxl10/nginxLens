import test from 'node:test'
import assert from 'node:assert/strict'
import { isNewerVersion } from '../src/utils/version.ts'

test('compares stable release versions numerically', () => {
  assert.equal(isNewerVersion('1.3.1', '1.3.2'), true)
  assert.equal(isNewerVersion('1.3.1', 'v1.10.0'), true)
  assert.equal(isNewerVersion('1.3.1', '1.3.1'), false)
  assert.equal(isNewerVersion('1.3.1', '1.2.99'), false)
  assert.equal(isNewerVersion('1.3.1', '1.4.0-beta'), false)
  assert.equal(isNewerVersion('1.3.1', 'invalid'), false)
})
