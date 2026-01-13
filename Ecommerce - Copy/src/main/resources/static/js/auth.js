// Authentication Management
let currentUser = null;

// Load user from localStorage on page load
function loadUser() {
    const userStr = localStorage.getItem('currentUser');
    if (userStr) {
        currentUser = JSON.parse(userStr);
        updateUI();
    }
}

// Save user to localStorage
function saveUser(user) {
    currentUser = user;
    localStorage.setItem('currentUser', JSON.stringify(user));
    updateUI();
}

// Clear user from localStorage
function clearUser() {
    currentUser = null;
    localStorage.removeItem('currentUser');
    updateUI();
}

// Update UI based on auth state
function updateUI() {
    const authButtons = document.getElementById('auth-buttons');
    const userInfo = document.getElementById('user-info');
    const userName = document.getElementById('user-name');
    
    if (currentUser) {
        if (authButtons) authButtons.style.display = 'none';
        if (userInfo) userInfo.style.display = 'flex';
        if (userName) userName.textContent = currentUser.name;
    } else {
        if (authButtons) authButtons.style.display = 'flex';
        if (userInfo) userInfo.style.display = 'none';
    }
    
    // Update cart count if user is logged in
    if (currentUser) {
        updateCartCount();
    }
}

// Show login modal
function showLoginModal() {
    document.getElementById('login-modal').style.display = 'block';
}

// Show register modal
function showRegisterModal() {
    document.getElementById('register-modal').style.display = 'block';
}

// Close modal
function closeModal(modalId) {
    document.getElementById(modalId).style.display = 'none';
}

// Close modal when clicking outside
window.onclick = function(event) {
    const modals = document.querySelectorAll('.modal');
    modals.forEach(modal => {
        if (event.target === modal) {
            modal.style.display = 'none';
        }
    });
}

// Login form handler
document.addEventListener('DOMContentLoaded', () => {
    loadUser();
    
    const loginForm = document.getElementById('login-form');
    if (loginForm) {
        loginForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const email = document.getElementById('login-email').value;
            const password = document.getElementById('login-password').value;
            
            try {
                const user = await userAPI.login(email, password);
                saveUser(user);
                closeModal('login-modal');
                loginForm.reset();
                alert('Login successful!');
                // Reload page to update UI
                window.location.reload();
            } catch (error) {
                alert('Login failed: ' + error.message);
            }
        });
    }
    
    // Register form handler
    const registerForm = document.getElementById('register-form');
    if (registerForm) {
        registerForm.addEventListener('submit', async (e) => {
            e.preventDefault();
            const userData = {
                name: document.getElementById('register-name').value,
                email: document.getElementById('register-email').value,
                password: document.getElementById('register-password').value,
                address: document.getElementById('register-address').value,
                phone: document.getElementById('register-phone').value
            };
            
            try {
                const user = await userAPI.register(userData);
                saveUser(user);
                closeModal('register-modal');
                registerForm.reset();
                alert('Registration successful!');
                // Reload page to update UI
                window.location.reload();
            } catch (error) {
                alert('Registration failed: ' + error.message);
            }
        });
    }
});

// Logout
function logout() {
    clearUser();
    alert('Logged out successfully!');
    window.location.href = 'index.html';
}

// Get current user
function getCurrentUser() {
    return currentUser;
}

// Check if user is logged in
function isLoggedIn() {
    return currentUser !== null;
}

// Update cart count
async function updateCartCount() {
    if (!currentUser) {
        const cartCountElements = document.querySelectorAll('#cart-count');
        cartCountElements.forEach(el => el.textContent = '0');
        return;
    }
    
    try {
        const cartItems = await cartAPI.getCart(currentUser.id);
        const count = cartItems.reduce((sum, item) => sum + item.quantity, 0);
        const cartCountElements = document.querySelectorAll('#cart-count');
        cartCountElements.forEach(el => el.textContent = count);
    } catch (error) {
        console.error('Error updating cart count:', error);
    }
}

