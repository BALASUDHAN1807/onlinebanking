// A second click on a form that is already on its way does nothing.
// The server also refuses repeats, so this is only a courtesy.
document.addEventListener('submit', (event) => {
  const form = event.target;
  if (form.method !== 'post') return;
  if (form.dataset.sent) event.preventDefault();
  form.dataset.sent = 'yes';
});

// A page brought back from memory by the back button has old balances and used forms, so load it again.
window.addEventListener('pageshow', (event) => {
  if (event.persisted) window.location.reload();
});
