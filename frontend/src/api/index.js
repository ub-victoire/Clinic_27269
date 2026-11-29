import { mockClient } from './mockClient.js';

// Stable integration seam: replace this client with the live HTTP client.
export const api = mockClient;
