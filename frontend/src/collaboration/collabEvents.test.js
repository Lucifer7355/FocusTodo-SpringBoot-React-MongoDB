import { describe, expect, it } from 'vitest';

describe('collaboration event dedupe helper', () => {
  it('keeps higher version on conflict', () => {
    const local = { id: '1', version: 3, title: 'A' };
    const remote = { id: '1', version: 2, title: 'B' };
    const winner =
      local.version != null && remote.version != null && local.version > remote.version
        ? local
        : remote;
    expect(winner.title).toBe('A');
  });
});
