// GIFT CART Interactive Helpers
function copyCouponCode(code, btnElement) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(code).then(() => {
            showCopyFeedback(btnElement, code);
        });
    } else {
        const tempInput = document.createElement('input');
        tempInput.value = code;
        document.body.appendChild(tempInput);
        tempInput.select();
        document.execCommand('copy');
        document.body.removeChild(tempInput);
        showCopyFeedback(btnElement, code);
    }
}

function showCopyFeedback(btn, code) {
    if (!btn) return;
    const originalHtml = btn.innerHTML;
    btn.innerHTML = '<i class="bi bi-check2"></i> Copied';
    btn.classList.add('btn-success');
    btn.classList.remove('btn-outline-purple');
    setTimeout(() => {
        btn.innerHTML = originalHtml;
        btn.classList.remove('btn-success');
        btn.classList.add('btn-outline-purple');
    }, 1500);
}

// Live Coupon Validator in Cart / Checkout
async function previewCouponValidation(codeInputId, resultBoxId) {
    const input = document.getElementById(codeInputId);
    const box = document.getElementById(resultBoxId);
    if (!input || !box) return;
    const code = input.value.trim();
    if (!code) {
        box.innerHTML = '<div class="text-danger small mt-2">Please enter a coupon code first.</div>';
        return;
    }
    try {
        const res = await fetch('/api/coupons/validate?code=' + encodeURIComponent(code));
        const data = await res.json();
        if (data.valid) {
            box.innerHTML = `<div class="alert alert-success py-2 px-3 small mt-2 mb-0">
                <i class="bi bi-check-circle-fill me-1"></i> ${data.message} (Final Total: <strong>₹${data.finalAmount}</strong>)
            </div>`;
        } else {
            box.innerHTML = `<div class="alert alert-danger py-2 px-3 small mt-2 mb-0">
                <i class="bi bi-exclamation-triangle-fill me-1"></i> ${data.message}
            </div>`;
        }
    } catch (e) {
        box.innerHTML = '';
    }
}

// Toggle percentage vs flat fields in Admin Add/Edit Coupon page
function toggleDiscountFields() {
    const typeSelect = document.getElementById('discountType');
    if (!typeSelect) return;
    const pctGroup = document.getElementById('percentageGroup');
    const flatGroup = document.getElementById('flatGroup');
    const maxGroup = document.getElementById('maxDiscountGroup');
    if (typeSelect.value === 'FLAT') {
        if (pctGroup) pctGroup.style.display = 'none';
        if (maxGroup) maxGroup.style.display = 'none';
        if (flatGroup) flatGroup.style.display = 'block';
    } else {
        if (pctGroup) pctGroup.style.display = 'block';
        if (maxGroup) maxGroup.style.display = 'block';
        if (flatGroup) flatGroup.style.display = 'none';
    }
}

document.addEventListener('DOMContentLoaded', () => {
    toggleDiscountFields();
});
