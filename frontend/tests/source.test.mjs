import test from 'node:test'
import assert from 'node:assert/strict'
import { validLogFormat } from '../src/views/nginxlens/log-format/validLogFormat.ts'

test('custom formats match Agent field and byte limits', () => {
  const combined = '$remote_addr [$time_local] "$request" $status'
  assert.equal(validLogFormat(combined), true)
  assert.equal(validLogFormat('$remote_addr $time_iso8601 $request_method $uri $status'), true)
  for (const invalid of [
    combined + ' $status',
    combined.replace('$request', '$uri'),
    combined.replace(' ', '\n'),
    combined + '量'.repeat(1400)
  ])
    assert.equal(validLogFormat(invalid), false)
})
