let cartItems = [];

// Load cart items
document.addEventListener('DOMContentLoaded', async () => {
    const user = getCurrentUser();
    if (!user) {
        document.getElementById('cart-container').style.display = 'none';
        document.getElementById('empty-cart').style.display = 'block';
        document.getElementById('empty-cart').innerHTML = `
            <p>Please login to view your cart</p>
            <a href="index.html" class="btn btn-primary">Go to Home</a>
        `;
        return;
    }
    
    try {
        await loadCart(user.id);
        updateCartCount();
    } catch (error) {
        console.error('Error loading cart:', error);
    }
});

async function loadCart(userId) {
    try {
        cartItems = await cartAPI.getCart(userId);
        displayCartItems();
        updateSummary();
    } catch (error) {
        console.error('Error loading cart:', error);
    }
}

function displayCartItems() {
    const container = document.getElementById('cart-items');
    const emptyCart = document.getElementById('empty-cart');
    const cartContainer = document.getElementById('cart-container');
    
    if (cartItems.length === 0) {
        if (container) container.style.display = 'none';
        if (cartContainer) cartContainer.style.display = 'none';
        if (emptyCart) {
            emptyCart.style.display = 'block';
            emptyCart.innerHTML = `
                <p>Your cart is empty</p>
                <a href="products.html" class="btn btn-primary">Continue Shopping</a>
            `;
        }
        return;
    }
    
    if (container) container.style.display = 'block';
    if (cartContainer) cartContainer.style.display = 'grid';
    if (emptyCart) emptyCart.style.display = 'none';
    
    if (container) {
        container.innerHTML = cartItems.map(item => {
            const imageDisplay = item.product.imageUrl && item.product.imageUrl.startsWith('http') 
                ? `<img src="${item.product.imageUrl}" alt="${item.product.name}" style="width: 100%; height: 100%; object-fit: cover; border-radius: 4px;">`
                : (item.product.imageUrl || '📦');
            
            return `
            <div class="cart-item">
                <div class="cart-item-image">${imageDisplay}</div>
                <div class="cart-item-info">
                    <div class="cart-item-name">${item.product.name}</div>
                    <div class="cart-item-price">$${item.product.price.toFixed(2)}</div>
                    <div class="cart-item-quantity">
                        <button class="quantity-btn" onclick="updateQuantity(${item.id}, ${item.quantity - 1})">-</button>
                        <input type="number" class="quantity-input" value="${item.quantity}" 
                               onchange="updateQuantity(${item.id}, this.value)" min="1">
                        <button class="quantity-btn" onclick="updateQuantity(${item.id}, ${item.quantity + 1})">+</button>
                        <button class="btn btn-danger" onclick="removeFromCart(${item.id})" style="margin-left: auto;">Remove</button>
                    </div>
                </div>
            </div>
        `;
        }).join('');
    }
}

async function updateQuantity(cartItemId, quantity) {
    if (quantity < 1) {
        removeFromCart(cartItemId);
        return;
    }
    
    try {
        await cartAPI.updateCartItem(cartItemId, parseInt(quantity));
        const user = getCurrentUser();
        await loadCart(user.id);
        updateCartCount();
    } catch (error) {
        console.error('Error updating quantity:', error);
        // Reload cart to sync state
        const user = getCurrentUser();
        if (user) {
            await loadCart(user.id);
        }
    }
}

async function removeFromCart(cartItemId) {
    try {
        await cartAPI.removeFromCart(cartItemId);
        const user = getCurrentUser();
        await loadCart(user.id);
        updateCartCount();
        showToast('Item removed from cart', 'success');
    } catch (error) {
        console.error('Error removing item:', error);
        showToast('Failed to remove item', 'error');
        // Reload cart to sync state
        const user = getCurrentUser();
        if (user) {
            await loadCart(user.id);
        }
    }
}

function updateSummary() {
    const subtotal = cartItems.reduce((sum, item) => 
        sum + (item.product.price * item.quantity), 0);
    
    const subtotalEl = document.getElementById('subtotal');
    const totalEl = document.getElementById('total');
    const checkoutBtn = document.getElementById('checkout-btn');
    
    if (subtotalEl) subtotalEl.textContent = `$${subtotal.toFixed(2)}`;
    if (totalEl) totalEl.textContent = `$${subtotal.toFixed(2)}`;
    if (checkoutBtn) checkoutBtn.disabled = cartItems.length === 0;
}

function showToast(message, type = 'success') {
    // Remove existing toast if any
    const existingToast = document.querySelector('.toast');
    if (existingToast) {
        existingToast.remove();
    }
    
    // Create toast element
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.innerHTML = `
        <span>${type === 'success' ? '✓' : '✕'}</span>
        <span>${message}</span>
    `;
    
    document.body.appendChild(toast);
    
    // Auto remove after 3 seconds
    setTimeout(() => {
        toast.classList.add('hide');
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

function checkout() {
    const user = getCurrentUser();
    if (!user) {
        showToast('Please login to checkout', 'error');
        showLoginModal();
        return;
    }
    
    if (cartItems.length === 0) {
        showToast('Your cart is empty', 'error');
        return;
    }
    
    document.getElementById('checkout-modal').style.display = 'block';
    
    const checkoutForm = document.getElementById('checkout-form');
    if (checkoutForm) {
        checkoutForm.onsubmit = async (e) => {
            e.preventDefault();
            const shippingAddress = document.getElementById('shipping-address').value;
            const submitButton = checkoutForm.querySelector('button[type="submit"]');
            
            if (!shippingAddress) {
                showToast('Please enter shipping address', 'error');
                return;
            }
            
            // Disable button and show loading
            if (submitButton) {
                const originalText = submitButton.textContent;
                submitButton.disabled = true;
                submitButton.textContent = 'Placing Order...';
                
                try {
                    const order = await orderAPI.createOrder(user.id, shippingAddress);
                    closeModal('checkout-modal');
                    showToast('Order placed successfully! Order ID: ' + order.id, 'success');
                    updateCartCount();
                    
                    setTimeout(() => {
                        window.location.href = 'orders.html';
                    }, 1500);
                } catch (error) {
                    showToast('Error creating order: ' + error.message, 'error');
                    console.error('Checkout error:', error);
                    submitButton.textContent = originalText;
                    submitButton.disabled = false;
                }
            } else {
                try {
                    const order = await orderAPI.createOrder(user.id, shippingAddress);
                    closeModal('checkout-modal');
                    showToast('Order placed successfully! Order ID: ' + order.id, 'success');
                    updateCartCount();
                    
                    setTimeout(() => {
                        window.location.href = 'orders.html';
                    }, 1500);
                } catch (error) {
                    showToast('Error creating order: ' + error.message, 'error');
                    console.error('Checkout error:', error);
                }
            }
        };
    }
}

