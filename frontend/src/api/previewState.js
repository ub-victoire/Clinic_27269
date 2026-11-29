export function getPreviewState() {
  const query = new URLSearchParams(window.location.search).get('previewState');
  const stored = window.localStorage.getItem('previewState');
  const state = query || stored || 'data';
  return ['data', 'loading', 'empty', 'error'].includes(state) ? state : 'data';
}

export function setPreviewState(state) {
  window.localStorage.setItem('previewState', state);
  const url = new URL(window.location.href);
  url.searchParams.set('previewState', state);
  window.history.replaceState({}, '', url);
}
