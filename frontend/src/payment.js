import { api, loadScript } from './api';

// Opens Razorpay Checkout for an order that is waiting for payment.
// The signature is verified by OUR BACKEND (never trust the browser alone).
export async function payForOrder(orderId, user) {
  await loadScript('https://checkout.razorpay.com/v1/checkout.js');
  const info = await api(`/payments/razorpay/order/${orderId}`, { method: 'POST' });

  return new Promise((resolve, reject) => {
    const rz = new window.Razorpay({
      key: info.keyId,
      amount: info.amount,
      currency: info.currency,
      order_id: info.razorpayOrderId,
      name: 'DineFlow',
      description: `Order #${orderId}`,
      prefill: { name: user.name, email: user.email },
      theme: { color: '#e4572e' },
      handler: async (resp) => {
        try {
          resolve(await api('/payments/razorpay/verify', {
            method: 'POST',
            body: {
              orderId,
              razorpayOrderId: resp.razorpay_order_id,
              razorpayPaymentId: resp.razorpay_payment_id,
              razorpaySignature: resp.razorpay_signature,
            },
          }));
        } catch (e) {
          reject(e);
        }
      },
      modal: { ondismiss: () => reject(new Error('Payment not completed. You can pay later from My Orders.')) },
    });
    rz.on('payment.failed', (r) => reject(new Error(r.error?.description || 'Payment failed')));
    rz.open();
  });
}
