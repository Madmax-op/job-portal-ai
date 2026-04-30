// utils.js

function ensureToastContainer() {
  let container = document.getElementById('toast');
  if (!container) {
    container = document.createElement('div');
    container.id = 'toast';
    document.body.appendChild(container);
  }

  // Treat `#toast` as a container (not a single toast).
  container.className =
    'fixed top-4 right-4 z-50 flex flex-col gap-3 w-[92vw] max-w-sm pointer-events-none';
  container.setAttribute('role', 'region');
  container.setAttribute('aria-live', 'polite');
  container.classList.remove('hidden');
  return container;
}

function toastStyle(type) {
  switch (type) {
    case 'success':
      return {
        ring: 'ring-green-200',
        iconWrap: 'bg-green-100 text-green-700',
        title: 'Success',
      };
    case 'error':
      return {
        ring: 'ring-red-200',
        iconWrap: 'bg-red-100 text-red-700',
        title: 'Error',
      };
    case 'info':
    default:
      return {
        ring: 'ring-blue-200',
        iconWrap: 'bg-blue-100 text-blue-700',
        title: 'Info',
      };
  }
}

// Show toast message (reusable UI component)
export function showToast(message, type = 'success') {
  const container = ensureToastContainer();
  const { ring, iconWrap, title } = toastStyle(type);

  const toast = document.createElement('div');
  toast.className = [
    'pointer-events-auto',
    'rounded-xl border border-gray-200 bg-white shadow-lg',
    'ring-1',
    ring,
    'px-4 py-3',
    'flex gap-3 items-start',
    'transition duration-200 ease-out',
    'opacity-0 translate-y-2',
  ].join(' ');

  const icon = document.createElement('div');
  icon.className = `mt-0.5 flex h-8 w-8 items-center justify-center rounded-lg ${iconWrap}`;
  icon.innerHTML =
    type === 'error'
      ? `<svg class="h-5 w-5" viewBox="0 0 20 20" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm2.707-10.707a1 1 0 00-1.414-1.414L10 7.586 8.707 6.293a1 1 0 10-1.414 1.414L8.586 9l-1.293 1.293a1 1 0 101.414 1.414L10 10.414l1.293 1.293a1 1 0 001.414-1.414L11.414 9l1.293-1.293z" clip-rule="evenodd"/></svg>`
      : `<svg class="h-5 w-5" viewBox="0 0 20 20" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clip-rule="evenodd"/></svg>`;

  const content = document.createElement('div');
  content.className = 'min-w-0 flex-1';
  content.innerHTML = `
    <div class="text-sm font-semibold text-gray-900">${title}</div>
    <div class="mt-0.5 text-sm text-gray-600 break-words">${String(message ?? '')}</div>
  `;

  const closeBtn = document.createElement('button');
  closeBtn.type = 'button';
  closeBtn.className =
    'ml-1 inline-flex h-8 w-8 items-center justify-center rounded-lg text-gray-500 hover:bg-gray-100 hover:text-gray-700 focus:outline-none focus:ring-2 focus:ring-blue-500';
  closeBtn.setAttribute('aria-label', 'Dismiss notification');
  closeBtn.innerHTML =
    '<svg class="h-4 w-4" viewBox="0 0 20 20" fill="currentColor" aria-hidden="true"><path fill-rule="evenodd" d="M4.293 4.293a1 1 0 011.414 0L10 8.586l4.293-4.293a1 1 0 111.414 1.414L11.414 10l4.293 4.293a1 1 0 01-1.414 1.414L10 11.414l-4.293 4.293a1 1 0 01-1.414-1.414L8.586 10 4.293 5.707a1 1 0 010-1.414z" clip-rule="evenodd"/></svg>';

  const remove = () => {
    toast.classList.add('opacity-0', 'translate-y-2');
    toast.classList.remove('opacity-100', 'translate-y-0');
    window.setTimeout(() => {
      toast.remove();
      if (!container.children.length) container.classList.add('hidden');
    }, 180);
  };
  closeBtn.addEventListener('click', remove);

  toast.appendChild(icon);
  toast.appendChild(content);
  toast.appendChild(closeBtn);
  container.appendChild(toast);

  // trigger enter animation
  requestAnimationFrame(() => {
    toast.classList.remove('opacity-0', 'translate-y-2');
    toast.classList.add('opacity-100', 'translate-y-0');
  });

  window.setTimeout(remove, 2800);
}

// Show/hide spinner
export function showSpinner(show = true) {
  const spinner = document.getElementById('spinner');
  if (spinner) spinner.classList.toggle('hidden', !show);
}

// Show/hide loading state
export function showLoading() {
  const spinner = document.getElementById('spinner');
  if (spinner) spinner.classList.remove('hidden');
}

export function hideLoading() {
  const spinner = document.getElementById('spinner');
  if (spinner) spinner.classList.add('hidden');
}

// Simple form validation
export function validateEmail(email) {
  return /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email);
}

export function validatePassword(password) {
  return password.length >= 6;
} 