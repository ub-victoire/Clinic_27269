import { afterEach, describe, expect, it } from 'vitest';
import { cleanup } from '@testing-library/react';
import { officeApi } from './officeApi.js';
import { resetPreviewOffices } from '../api/mockClient.js';

afterEach(() => {
  cleanup();
  localStorage.removeItem('previewState');
  window.history.replaceState({}, '', '/');
  resetPreviewOffices();
});

describe('office API mock seam', () => {
  it('lists the approved sample offices', async () => {
    const offices = await officeApi.listOffices();
    expect(offices.map(({ roomNumber }) => roomNumber)).toEqual([
      'Room 101', 'Room 204', 'Room 305', 'Room 410',
    ]);
  });

  it('updates room numbers and prevents deleting an assigned office', async () => {
    const updated = await officeApi.updateOffice(1, { roomNumber: 'Room 110' });
    expect(updated.roomNumber).toBe('Room 110');
    await expect(officeApi.deleteOffice(2)).rejects.toThrow(/assigned/i);
  });
});
