let allProducts = [];

// Load all products
document.addEventListener('DOMContentLoaded', async () => {
    try {
        allProducts = await productAPI.getAll();
        
        // Load cart items to check which products are already added
        const user = getCurrentUser();
        let cartProductIds = new Set();
        if (user) {
            try {
                const cartItems = await cartAPI.getCart(user.id);
                cartProductIds = new Set(cartItems.map(item => item.product.id));
            } catch (error) {
                console.error('Error loading cart:', error);
            }
        }
        
        displayProducts(allProducts, cartProductIds);
        updateCartCount();
    } catch (error) {
        console.error('Error loading products:', error);
    }
});

function displayProducts(products, cartProductIds = new Set()) {
    const container = document.getElementById('products-container');
    if (!container) return;
    
    if (products.length === 0) {
        container.innerHTML = '<p>No products found</p>';
        return;
    }
    
    container.innerHTML = products.map(product => {
        const isInCart = cartProductIds.has(product.id);
        const buttonStyle = isInCart 
            ? 'color: #f44336; background: white; border: 1px solid #f44336;'
            : '';
        const buttonText = isInCart ? 'Added' : 'Add to Cart';
        
        const imageDisplay = product.imageUrl && product.imageUrl.startsWith('http') 
            ? `<img src="${product.imageUrl}" alt="${product.name}" style="width: 100%; height: 100%; object-fit: cover;">`
            : (product.imageUrl || '📦');
        
        return `
        <div class="product-card" onclick="viewProduct(${product.id})">
            <div class="product-image">${imageDisplay}</div>
            <div class="product-info">
                <div class="product-name">${product.name}</div>
                <div class="product-description">${product.description || ''}</div>
                <div class="product-price">${product.price.toFixed(2)}</div>
                <div class="product-stock">In Stock</div>
                <div style="margin-bottom: 0.5rem; color: #878787; font-size: 12px;">${product.category}</div>
                <button onclick="event.stopPropagation(); addToCart(${product.id}, this)" class="btn btn-primary" style="width: 100%; margin-top: auto; ${buttonStyle}">
                    ${buttonText}
                </button>
            </div>
        </div>
    `;
    }).join('');
}

async function addToCart(productId, buttonElement) {
    const user = getCurrentUser();
    if (!user) {
        showLoginModal();
        return;
    }
    
    // Get button element if not provided
    if (!buttonElement) {
        buttonElement = event?.target || document.querySelector(`button[onclick*="addToCart(${productId})"]`);
    }
    
    // Show loading state
    if (buttonElement) {
        const originalText = buttonElement.textContent;
        buttonElement.disabled = true;
        buttonElement.textContent = 'Adding...';
        
        try {
            await cartAPI.addToCart(user.id, productId, 1);
            updateCartCount();
            
            // Show success state - "Added" in red (permanent)
            buttonElement.textContent = 'Added';
            buttonElement.style.color = '#f44336';
            buttonElement.style.background = 'white';
            buttonElement.style.border = '1px solid #f44336';
            buttonElement.disabled = false;
        } catch (error) {
            console.error('Error adding to cart:', error);
            buttonElement.textContent = originalText;
            buttonElement.disabled = false;
        }
    } else {
        // Fallback if button not found
        try {
            await cartAPI.addToCart(user.id, productId, 1);
            updateCartCount();
        } catch (error) {
            console.error('Error adding to cart:', error);
        }
    }
}


async function searchProducts() {
    const keyword = document.getElementById('search-input').value.toLowerCase();
    
    // Load cart items to check which products are already added
    const user = getCurrentUser();
    let cartProductIds = new Set();
    if (user) {
        try {
            const cartItems = await cartAPI.getCart(user.id);
            cartProductIds = new Set(cartItems.map(item => item.product.id));
        } catch (error) {
            console.error('Error loading cart:', error);
        }
    }
    
    if (!keyword) {
        displayProducts(allProducts, cartProductIds);
        return;
    }
    
    const filtered = allProducts.filter(product => 
        product.name.toLowerCase().includes(keyword) ||
        (product.description && product.description.toLowerCase().includes(keyword))
    );
    displayProducts(filtered, cartProductIds);
}

async function filterByCategory() {
    const category = document.getElementById('category-filter').value;
    
    // Load cart items to check which products are already added
    const user = getCurrentUser();
    let cartProductIds = new Set();
    if (user) {
        try {
            const cartItems = await cartAPI.getCart(user.id);
            cartProductIds = new Set(cartItems.map(item => item.product.id));
        } catch (error) {
            console.error('Error loading cart:', error);
        }
    }
    
    if (!category) {
        displayProducts(allProducts, cartProductIds);
        return;
    }
    
    const filtered = allProducts.filter(product => product.category === category);
    displayProducts(filtered, cartProductIds);
}

async function viewProduct(productId) {
    const user = getCurrentUser();
    if (user) {
        try {
            await recommendationAPI.recordView(user.id, productId);
        } catch (error) {
            console.error('Error recording view:', error);
        }
    }
    // You can navigate to a product detail page here
    // For now, we'll just record the view
}

