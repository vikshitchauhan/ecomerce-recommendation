// Load user orders
document.addEventListener('DOMContentLoaded', async () => {
    const user = getCurrentUser();
    if (!user) {
        document.getElementById('orders-container').style.display = 'none';
        document.getElementById('no-orders').style.display = 'block';
        document.getElementById('no-orders').innerHTML = `
            <p>Please login to view your orders</p>
            <a href="index.html" class="btn btn-primary">Go to Home</a>
        `;
        return;
    }
    
    try {
        await loadOrders(user.id);
        updateCartCount();
    } catch (error) {
        console.error('Error loading orders:', error);
    }
});

async function loadOrders(userId) {
    try {
        const orders = await orderAPI.getUserOrders(userId);
        displayOrders(orders);
    } catch (error) {
        console.error('Error loading orders:', error);
    }
}

function displayOrders(orders) {
    const container = document.getElementById('orders-container');
    const noOrders = document.getElementById('no-orders');
    
    if (orders.length === 0) {
        if (container) container.style.display = 'none';
        if (noOrders) noOrders.style.display = 'block';
        return;
    }
    
    if (container) container.style.display = 'block';
    if (noOrders) noOrders.style.display = 'none';
    
    if (container) {
        container.innerHTML = orders.map(order => `
            <div class="order-card">
                <div class="order-header">
                    <div>
                        <h3>Order #${order.id}</h3>
                        <p>Date: ${new Date(order.orderDate).toLocaleDateString()}</p>
                    </div>
                    <div>
                        <span class="order-status ${order.status}">${order.status}</span>
                        <div style="margin-top: 0.5rem; font-size: 1.2rem; font-weight: bold;">
                            Total: $${order.totalAmount.toFixed(2)}
                        </div>
                    </div>
                </div>
                <div>
                    <p><strong>Shipping Address:</strong> ${order.shippingAddress || 'N/A'}</p>
                </div>
                <div class="order-items">
                    <h4>Items:</h4>
                    ${order.orderItems.map(item => `
                        <div class="order-item">
                            <span>${item.product.name} x ${item.quantity}</span>
                            <span>$${(item.price * item.quantity).toFixed(2)}</span>
                        </div>
                    `).join('')}
                </div>
            </div>
        `).join('');
    }
}

