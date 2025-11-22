// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    initializeSidebar();
    loadPaymentSummary();
});

// Load payment summary for the person
async function loadPaymentSummary() {
    const loading = document.getElementById('loading');
    const table = document.getElementById('paymentsTable');
    const tableBody = document.getElementById('paymentsTableBody');
    const summaryCards = document.getElementById('summaryCards');
    
    // Get person ID from URL
    const pathParts = window.location.pathname.split('/');
    const personId = pathParts[pathParts.length - 1];
    
    if (loading) loading.style.display = 'block';
    if (table) table.style.display = 'none';
    if (summaryCards) summaryCards.style.display = 'none';
    
    try {
        const response = await fetch(`/api/payments/person/${personId}/summary`);
        if (!response.ok) {
            throw new Error('Failed to load payment summary');
        }
        
        const data = await response.json();
        
        if (loading) loading.style.display = 'none';
        
        // Update header
        const personNameHeader = document.getElementById('personNameHeader');
        if (personNameHeader) {
            personNameHeader.textContent = `Payment Summary - ${data.personName}`;
        }
        
        // Update summary cards
        if (summaryCards) {
            summaryCards.style.display = 'grid';
            
            const totalCreditsEl = document.getElementById('totalCredits');
            const creditCountEl = document.getElementById('creditCount');
            const totalDebitsEl = document.getElementById('totalDebits');
            const debitCountEl = document.getElementById('debitCount');
            const balanceEl = document.getElementById('balance');
            
            if (totalCreditsEl) {
                totalCreditsEl.textContent = formatCurrency(data.totalCredits || 0);
            }
            if (creditCountEl) {
                creditCountEl.textContent = `${data.creditCount} transaction${data.creditCount !== 1 ? 's' : ''}`;
            }
            if (totalDebitsEl) {
                totalDebitsEl.textContent = formatCurrency(data.totalDebits || 0);
            }
            if (debitCountEl) {
                debitCountEl.textContent = `${data.debitCount} transaction${data.debitCount !== 1 ? 's' : ''}`;
            }
            if (balanceEl) {
                balanceEl.textContent = formatCurrency(data.balance || 0);
            }
            
            const goldBalanceEl = document.getElementById('goldBalance');
            if (goldBalanceEl) {
                const goldBalance = data.goldBalance || 0;
                goldBalanceEl.textContent = formatGramsValue(goldBalance);
            }
            
            const goldCountEl = document.getElementById('goldCount');
            if (goldCountEl) {
                const goldCount = data.goldCount || 0;
                goldCountEl.textContent = `${goldCount} transaction${goldCount !== 1 ? 's' : ''}`;
            }
            
            const silverBalanceEl = document.getElementById('silverBalance');
            if (silverBalanceEl) {
                const silverBalance = data.silverBalance || 0;
                silverBalanceEl.textContent = formatGramsValue(silverBalance);
            }
            
            const silverCountEl = document.getElementById('silverCount');
            if (silverCountEl) {
                const silverCount = data.silverCount || 0;
                silverCountEl.textContent = `${silverCount} transaction${silverCount !== 1 ? 's' : ''}`;
            }
        }
        
        // Render payments table
        if (data.payments && data.payments.length > 0) {
            if (table) table.style.display = 'table';
            // Debug: log first payment to check structure
            if (data.payments.length > 0) {
                console.log('Sample payment data:', data.payments[0]);
            }
            renderPaymentsTable(data.payments);
        } else {
            if (tableBody) {
                tableBody.innerHTML = '<tr><td colspan="8" style="text-align: center; padding: 40px;">No payments found for this person.</td></tr>';
                if (table) table.style.display = 'table';
            }
        }
    } catch (error) {
        console.error('Error loading payment summary:', error);
        if (loading) loading.style.display = 'none';
        showAlert('Error loading payment summary. Please try again.', 'error');
    }
}

// Render payments table
function renderPaymentsTable(payments) {
    const tableBody = document.getElementById('paymentsTableBody');
    if (!tableBody) return;
    
    tableBody.innerHTML = payments.map(payment => {
        const paymentId = payment.id ? formatPaymentId(payment.id) : 'N/A';
        const paymentDate = payment.transactionDate ? formatDate(payment.transactionDate) : 'N/A';
        const paymentType = payment.type || 'N/A';
        const amount = payment.amount ? formatCurrency(payment.amount) : '₹0.00';
        // Handle itemType - check both itemType and item_type for compatibility
        let itemType = payment.itemType || payment.item_type;
        if (!itemType || itemType.trim() === '') {
            itemType = 'N/A';
        }
        // Handle grams
        const grams = payment.grams;
        const gramsDisplay = (grams != null && grams > 0) ? formatGrams(grams) : 'N/A';
        // Handle itemImageName - check both itemImageName and item_image_name for compatibility
        const itemImageName = payment.itemImageName || payment.item_image_name;
        let itemImage = 'N/A';
        if (itemImageName && itemImageName.trim() !== '') {
            itemImage = `<img src="/api/payments/${payment.id}/item-image" alt="${itemType}" style="max-width: 100px; max-height: 100px; cursor: pointer; border: 1px solid #ddd; border-radius: 4px;" onclick="window.open(this.src, '_blank')" onerror="this.onerror=null; this.parentElement.innerHTML='N/A';">`;
        }
        const uploadedFile = payment.fileName ? 
            `<a href="#" class="file-link" onclick="downloadPaymentFile(${payment.id})">${payment.fileName}</a>` : 
            'N/A';
        
        return `
            <tr>
                <td>${paymentId}</td>
                <td>${paymentDate}</td>
                <td>${paymentType}</td>
                <td>${amount}</td>
                <td>${itemType}</td>
                <td>${gramsDisplay}</td>
                <td>${itemImage}</td>
                <td>${uploadedFile}</td>
            </tr>
        `;
    }).join('');
}

// Format grams value (without "grams" text)
function formatGramsValue(grams) {
    if (!grams || grams === 0) return '0.000';
    return new Intl.NumberFormat('en-IN', {
        minimumFractionDigits: 3,
        maximumFractionDigits: 3
    }).format(grams);
}

// Format grams (with "grams" text for table display)
function formatGrams(grams) {
    if (!grams || grams === 0) return '0.000 grams';
    return new Intl.NumberFormat('en-IN', {
        minimumFractionDigits: 3,
        maximumFractionDigits: 3
    }).format(grams) + ' grams';
}

// Download payment file
async function downloadPaymentFile(paymentId) {
    try {
        const response = await fetch(`/api/payments/${paymentId}/file`);
        if (response.ok) {
            const blob = await response.blob();
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            const contentDisposition = response.headers.get('Content-Disposition');
            let filename = 'receipt.pdf';
            if (contentDisposition) {
                const filenameMatch = contentDisposition.match(/filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/i);
                if (filenameMatch && filenameMatch[1]) {
                    filename = filenameMatch[1].replace(/['"]/g, '').trim();
                    // Remove trailing underscore if present
                    if (filename.endsWith('_')) {
                        filename = filename.slice(0, -1);
                    }
                }
            }
            a.download = filename;
            document.body.appendChild(a);
            a.click();
            window.URL.revokeObjectURL(url);
            document.body.removeChild(a);
        } else {
            showAlert('File not found for this payment.', 'error');
        }
    } catch (error) {
        console.error('Error downloading file:', error);
        showAlert('Error downloading file. Please try again.', 'error');
    }
}

