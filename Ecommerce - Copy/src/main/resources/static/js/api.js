const API_BASE_URL = 'http://localhost:8080/api';

/**
 * Universal API helper that safely handles:
 * - 204 No Content (returns null)
 * - JSON and plain-text responses
 * - Meaningful error messages
 */
async function apiCall(endpoint, options = {}) {
  try {
    const response = await fetch(`${API_BASE_URL}${endpoint}`, {
      headers: {
        'Content-Type': 'application/json',
        ...options.headers
      },
      ...options
    });

    // Read body once safely (works for empty bodies too)
    const raw = await response.text();

    if (!response.ok) {
      let message = response.statusText || 'Request failed';
      try {
        if (raw && raw.trim() !== '') {
          const parsed = JSON.parse(raw);
          message = parsed.error || parsed.message || message;
        }
      } catch {
        if (raw && raw.trim() !== '') {
          message = raw;
        }
      }
      throw new Error(`${message} (${response.status})`);
    }

    // Success with no body (e.g., 204) → return null
    if (!raw || raw.trim() === '') return null;

    // Try parse JSON, fallback to plain text
    try {
      return JSON.parse(raw);
    } catch {
      return raw;
    }
  } catch (error) {
    console.error('API Error:', error);
    throw error;
  }
}

// Product API
const productAPI = {
  getAll: () => apiCall('/products'),
  getById: (id) => apiCall(`/products/${id}`),
  getByCategory: (category) => apiCall(`/products/category/${encodeURIComponent(category)}`),
  search: (keyword) => apiCall(`/products/search?keyword=${encodeURIComponent(keyword)}`)
};

// User API
const userAPI = {
  register: (userData) => apiCall('/users/register', {
    method: 'POST',
    body: JSON.stringify(userData)
  }),
  login: (email, password) => apiCall('/users/login', {
    method: 'POST',
    body: JSON.stringify({ email, password })
  }),
  getById: (id) => apiCall(`/users/${id}`),
  update: (id, userData) => apiCall(`/users/${id}`, {
    method: 'PUT',
    body: JSON.stringify(userData)
  })
};

// Cart API
const cartAPI = {
  getCart: (userId) => apiCall(`/cart/${userId}`),
  addToCart: (userId, productId, quantity) => apiCall('/cart/add', {
    method: 'POST',
    body: JSON.stringify({ userId, productId, quantity })
  }),
  updateCartItem: (cartItemId, quantity) => apiCall(`/cart/${cartItemId}`, {
    method: 'PUT',
    body: JSON.stringify({ quantity })
  }),
  removeFromCart: (cartItemId) => apiCall(`/cart/${cartItemId}`, {
    method: 'DELETE'
  }),
  clearCart: (userId) => apiCall(`/cart/clear/${userId}`, {
    method: 'DELETE'
  })
};

// Order API
const orderAPI = {
  createOrder: (userId, shippingAddress) => apiCall('/orders/create', {
    method: 'POST',
    body: JSON.stringify({ userId, shippingAddress })
  }),
  getUserOrders: (userId) => apiCall(`/orders/user/${userId}`),
  getOrderById: (orderId) => apiCall(`/orders/${orderId}`)
};

// Recommendation API
const recommendationAPI = {
  getUserRecommendations: (userId, limit = 10) => apiCall(`/recommendations/user/${userId}?limit=${encodeURIComponent(limit)}`),
  getSimilarProducts: (productId, limit = 5) => apiCall(`/recommendations/similar/${productId}?limit=${encodeURIComponent(limit)}`),
  recordView: (userId, productId) => apiCall('/recommendations/interaction/view', {
    method: 'POST',
    body: JSON.stringify({ userId, productId })
  }),
  recordRating: (userId, productId, rating) => apiCall('/recommendations/interaction/rating', {
    method: 'POST',
    body: JSON.stringify({ userId, productId, rating })
  })
};

