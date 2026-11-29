import { previewOffices } from '../mocks/data.js';
import { getPreviewState } from './previewState.js';

let offices = [...previewOffices];

function wait() {
  return new Promise((resolve) => window.setTimeout(resolve, 180));
}

async function beforeRead() {
  const state = getPreviewState();
  if (state === 'loading') await new Promise(() => {});
  if (state === 'error') throw new Error('Could not load the latest office assignments.');
  await wait();
  return state;
}

// Scaffold-only mock implementation; the integration step swaps src/api/index.js.
export const mockClient = {
  async listOffices() {
    const state = await beforeRead();
    return state === 'empty' ? [] : [...offices];
  },
  async getOffice(id) {
    const state = await beforeRead();
    if (state === 'empty') throw new Error('Office not found.');
    const office = offices.find((item) => item.officeId === Number(id));
    if (!office) throw new Error('Office not found.');
    return { ...office };
  },
  async updateOffice(id, input) {
    const office = offices.find((item) => item.officeId === Number(id));
    if (!office) throw new Error('Office not found.');
    const roomNumber = input.roomNumber.trim();
    if (offices.some((item) => item.officeId !== office.officeId && item.roomNumber.toLowerCase() === roomNumber.toLowerCase())) {
      throw new Error('That room number is already in use.');
    }
    office.roomNumber = roomNumber;
    return { ...office };
  },
  async deleteOffice(id) {
    const office = offices.find((item) => item.officeId === Number(id));
    if (!office) throw new Error('Office not found.');
    if (office.assigned) throw new Error('This office is assigned to a doctor and cannot be deleted.');
    offices = offices.filter((item) => item.officeId !== Number(id));
    return { officeId: String(id), message: 'Office deleted successfully.' };
  },
};

export function resetPreviewOffices() {
  offices = [...previewOffices];
}
