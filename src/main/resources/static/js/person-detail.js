// Global variables for filtering
let allPayments = []; // Store all payments for filtering

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    initializeSidebar();
    loadPaymentSummary();
    initializeReceiptSearch();
});

// Load payment summary for the person
async function loadPaymentSummary() {
    const loading = document.getElementById('loading');
    const table = document.getElementById('paymentsTable');
    const tableBody = document.getElementById('paymentsTableBody');
    const summaryCards = document.getElementById('summaryCards');
    
    // Get person ID from URL
    const pathParts = window.location.pathname.split('/').filter(part => part !== '');
    const personId = pathParts[pathParts.length - 1];
    
    console.log('Current URL:', window.location.pathname);
    console.log('Path parts:', pathParts);
    console.log('Extracted person ID:', personId);
    
    if (!personId || isNaN(personId)) {
        console.error('Invalid person ID:', personId);
        if (loading) loading.style.display = 'none';
        showAlert('Invalid person ID. Please check the URL.', 'error');
        return;
    }
    
    if (loading) loading.style.display = 'block';
    if (table) table.style.display = 'none';
    if (summaryCards) summaryCards.style.display = 'none';
    
    try {
        console.log('Fetching payment summary from:', `/api/payments/person/${personId}/summary`);
        const response = await fetch(`/api/payments/person/${personId}/summary`);
        console.log('Response status:', response.status, response.statusText);
        
        if (!response.ok) {
            const errorText = await response.text();
            console.error('Error response:', errorText);
            throw new Error(`Failed to load payment summary: ${response.status} ${response.statusText}`);
        }
        
        const data = await response.json();
        console.log('Payment summary data received:', data);
        
        if (loading) loading.style.display = 'none';
        
        // Update header
        const personNameHeader = document.getElementById('personNameHeader');
        if (personNameHeader) {
            personNameHeader.textContent = `Payment Summary - ${data.personName}`;
        }
        
        // Check if data is valid
        if (!data) {
            console.error('Payment summary data is null or undefined');
            if (loading) loading.style.display = 'none';
            if (summaryCards) summaryCards.style.display = 'grid'; // Show cards even if no data
            showAlert('No payment summary data received. Please try again.', 'error');
            return;
        }
        
        console.log('Updating summary cards with data:', {
            personName: data.personName,
            balance: data.balance,
            goldBalance: data.goldBalance,
            goldCount: data.goldCount,
            paymentsCount: data.payments ? data.payments.length : 0,
            fullData: data
        });
        
        // Ensure helper functions are available
        if (typeof formatCurrency === 'undefined') {
            console.error('formatCurrency function is not defined!');
            if (typeof window.formatCurrency === 'undefined') {
                // Define it here as fallback
                window.formatCurrency = function(amount) {
                    return new Intl.NumberFormat('en-IN', {
                        style: 'currency',
                        currency: 'INR'
                    }).format(amount || 0);
                };
            }
        }
        
        // Update summary cards
        if (summaryCards) {
            summaryCards.style.display = 'grid';
            
            // Total Credits - Commented out
            // const totalCreditsEl = document.getElementById('totalCredits');
            // const creditCountEl = document.getElementById('creditCount');
            // if (totalCreditsEl) {
            //     totalCreditsEl.textContent = formatCurrency(data.totalCredits || 0);
            // }
            // if (creditCountEl) {
            //     creditCountEl.textContent = `${data.creditCount} transaction${data.creditCount !== 1 ? 's' : ''}`;
            // }
            
            // Total Debits - Commented out
            // const totalDebitsEl = document.getElementById('totalDebits');
            // const debitCountEl = document.getElementById('debitCount');
            // if (totalDebitsEl) {
            //     totalDebitsEl.textContent = formatCurrency(data.totalDebits || 0);
            // }
            // if (debitCountEl) {
            //     debitCountEl.textContent = `${data.debitCount} transaction${data.debitCount !== 1 ? 's' : ''}`;
            // }
            
            const balanceEl = document.getElementById('balance');
            if (balanceEl) {
                try {
                    const balance = data.balance != null ? parseFloat(data.balance) : 0;
                    balanceEl.textContent = formatCurrency(balance);
                    console.log('Balance updated:', formatCurrency(balance));
                } catch (e) {
                    console.error('Error formatting balance:', e);
                    balanceEl.textContent = formatCurrency(0);
                }
            } else {
                console.warn('Balance element not found');
            }
            
            const goldBalanceEl = document.getElementById('goldBalance');
            if (goldBalanceEl) {
                try {
                    const goldBalance = data.goldBalance != null ? parseFloat(data.goldBalance) : 0;
                    goldBalanceEl.textContent = formatGramsValue(goldBalance);
                    console.log('Gold balance updated:', formatGramsValue(goldBalance));
                } catch (e) {
                    console.error('Error formatting gold balance:', e);
                    goldBalanceEl.textContent = '0.000';
                }
            } else {
                console.warn('Gold balance element not found');
            }
            
            const goldCountEl = document.getElementById('goldCount');
            if (goldCountEl) {
                try {
                    const goldCount = data.goldCount != null ? parseInt(data.goldCount) : 0;
                    goldCountEl.textContent = `${goldCount} transaction${goldCount !== 1 ? 's' : ''}`;
                    console.log('Gold count updated:', goldCount);
                } catch (e) {
                    console.error('Error formatting gold count:', e);
                    goldCountEl.textContent = '0 transactions';
                }
            } else {
                console.warn('Gold count element not found');
            }
            
            // SILVER - Commented out
            // const silverBalanceEl = document.getElementById('silverBalance');
            // if (silverBalanceEl) {
            //     const silverBalance = data.silverBalance || 0;
            //     silverBalanceEl.textContent = formatGramsValue(silverBalance);
            // }
            // 
            // const silverCountEl = document.getElementById('silverCount');
            // if (silverCountEl) {
            //     const silverCount = data.silverCount || 0;
            //     silverCountEl.textContent = `${silverCount} transaction${silverCount !== 1 ? 's' : ''}`;
            // }
        } else {
            console.warn('Summary cards element not found');
        }
        
        // Render payments table
        if (data.payments && data.payments.length > 0) {
            if (table) table.style.display = 'table';
            // Debug: log first payment to check structure
            if (data.payments.length > 0) {
                console.log('Sample payment data:', data.payments[0]);
                console.log('Receipt files in payment:', data.payments[0].receiptFiles);
            }
            // Store all payments for filtering
            allPayments = data.payments;
            renderPaymentsTable(allPayments);
        } else {
            allPayments = [];
            if (tableBody) {
                tableBody.innerHTML = '<tr><td colspan="12" style="text-align: center; padding: 40px;">No payments found for this person.</td></tr>';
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
        const initiatedTime = payment.transactionDate ? formatDate(payment.transactionDate) : 'N/A';
        
        // Format payment date (DD-MM-YYYY format)
        let paymentDateDisplay = '-';
        if (payment.paymentDate) {
            try {
                // Payment date comes as YYYY-MM-DD from backend
                const dateParts = payment.paymentDate.split('-');
                if (dateParts.length === 3) {
                    paymentDateDisplay = `${dateParts[2]}-${dateParts[1]}-${dateParts[0]}`;
                } else {
                    paymentDateDisplay = payment.paymentDate;
                }
            } catch (e) {
                paymentDateDisplay = payment.paymentDate || '-';
            }
        }
        
        // Handle receipt number - show from DB or default to '-'
        const receiptNumber = payment.receiptNumber && payment.receiptNumber.trim() !== '' ? payment.receiptNumber : '-';
        
        const paymentType = payment.type || 'N/A';
        const amount = payment.amount ? formatCurrency(payment.amount) : '₹0.00';
        
        // Determine debit and credit amounts based on payment type
        const debitAmount = (paymentType === 'DEBIT') ? amount : '-';
        const creditAmount = (paymentType === 'CREDIT') ? amount : '-';
        
        // Handle status - show from DB or default to '-'
        const status = payment.status && payment.status.trim() !== '' ? payment.status : '-';
        
        // Handle note1 - show from DB or default to '-'
        const note1 = payment.note1 && payment.note1.trim() !== '' ? payment.note1 : '-';
        
        // Handle itemType - check both itemType and item_type for compatibility
        let itemType = payment.itemType || payment.item_type;
        if (!itemType || itemType.trim() === '') {
            itemType = 'N/A';
        }
        // Handle grams
        const grams = payment.grams;
        const gramsDisplay = (grams != null && grams > 0) ? formatGrams(grams) : 'N/A';
        
        // Gold Type - show CREDIT/DEBIT only for GOLD items
        let goldPaymentType = '-';
        if (itemType && itemType.toUpperCase() === 'GOLD') {
            goldPaymentType = paymentType === 'CREDIT' ? 'CREDIT' : (paymentType === 'DEBIT' ? 'DEBIT' : '-');
        }
        
        // Item Image - Commented out
        // const itemImageName = payment.itemImageName || payment.item_image_name;
        // let itemImage = 'N/A';
        // if (itemImageName && itemImageName.trim() !== '') {
        //     itemImage = `<img src="/api/payments/${payment.id}/item-image" alt="${itemType}" style="max-width: 100px; max-height: 100px; cursor: pointer; border: 1px solid #ddd; border-radius: 4px;" onclick="window.open(this.src, '_blank')" onerror="this.onerror=null; this.parentElement.innerHTML='N/A';">`;
        // }
        
        // Handle receipt files - show download links separated by commas
        let uploadedFile = 'N/A';
        console.log('Payment ID:', payment.id, 'Receipt Files:', payment.receiptFiles, 'Full payment:', payment);
        
        // Check for receiptFiles in various possible formats
        let receiptFilesArray = null;
        if (payment.receiptFiles && Array.isArray(payment.receiptFiles) && payment.receiptFiles.length > 0) {
            receiptFilesArray = payment.receiptFiles;
        } else if (payment.receipt_files && Array.isArray(payment.receipt_files) && payment.receipt_files.length > 0) {
            receiptFilesArray = payment.receipt_files;
        }
        
        if (receiptFilesArray && receiptFilesArray.length > 0) {
            console.log('Processing receipt files:', receiptFilesArray);
            const receiptFileLinks = receiptFilesArray
                .filter(rf => rf != null && (rf.fileName || rf.file_name)) // Filter out null entries and entries without file names
                .map((rf, index) => {
                    const fileName = (rf.fileName || rf.file_name || 'File').replace(/</g, '&lt;').replace(/>/g, '&gt;');
                    const fileId = rf.id || rf.receiptFileId || rf.receipt_file_id;
                    console.log('Receipt file:', fileName, 'ID:', fileId);
                    if (fileId) {
                        return `<a href="#" class="file-link" onclick="downloadReceiptFile(${fileId}, event); return false;" style="color: #3498db; text-decoration: underline; cursor: pointer; white-space: nowrap;">${fileName}</a>`;
                    }
                    return fileName;
                })
                .filter(link => link && link.trim() !== '');
            
            console.log('Receipt file links:', receiptFileLinks);
            if (receiptFileLinks.length > 0) {
                uploadedFile = receiptFileLinks.join(', ');
            } else {
                console.warn('No valid receipt file links generated');
            }
        } else if (payment.fileName) {
            // Fallback to old single file if receiptFiles not available
            const fileName = payment.fileName.replace(/</g, '&lt;').replace(/>/g, '&gt;');
            uploadedFile = `<a href="#" class="file-link" onclick="downloadPaymentFile(${payment.id}, event); return false;" style="color: #3498db; text-decoration: underline; cursor: pointer;">${fileName}</a>`;
        }
        
        console.log('Final uploadedFile value:', uploadedFile);
        
        return `
            <tr>
                <td style="text-align: center;">
                    <a href="/edit-payment/${payment.id}" 
                       style="color: #3498db; text-decoration: underline; cursor: pointer; font-weight: bold;">
                        ${paymentId}
                    </a>
                </td>
                <td>${initiatedTime}</td>
                <td>${paymentDateDisplay}</td>
                <td style="text-align: center;">${receiptNumber}</td>
                <td style="text-align: right;">${debitAmount}</td>
                <td style="text-align: right;">${creditAmount}</td>
                <td style="text-align: center;">${itemType}</td>
                <td style="text-align: right;">${gramsDisplay}</td>
                <td style="text-align: center;">${goldPaymentType}</td>
                <td style="text-align: center;">${status}</td>
                <td>${note1}</td>
                <td style="word-wrap: break-word; max-width: 300px;">${uploadedFile}</td>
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

// Download receipt file
async function downloadReceiptFile(receiptFileId, event) {
    if (event) {
        event.preventDefault();
    }
    try {
        const response = await fetch(`/api/payments/receipt-files/${receiptFileId}`);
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
            showAlert('File not found.', 'error');
        }
    } catch (error) {
        console.error('Error downloading file:', error);
        showAlert('Error downloading file. Please try again.', 'error');
    }
}

// Download payment file (legacy - for old single file)
async function downloadPaymentFile(paymentId, event) {
    if (event) {
        event.preventDefault();
    }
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

// Initialize receipt search functionality
function initializeReceiptSearch() {
    const receiptSearchInput = document.getElementById('receiptSearch');
    if (!receiptSearchInput) return;
    
    let searchTimeout = null;
    
    receiptSearchInput.addEventListener('input', function() {
        const searchTerm = this.value.trim().toLowerCase();
        
        // Clear previous timeout
        if (searchTimeout) {
            clearTimeout(searchTimeout);
        }
        
        // Debounce: wait 300ms before filtering
        searchTimeout = setTimeout(() => {
            filterPaymentsByReceipt(searchTerm);
        }, 300);
    });
    
    // Clear search on Escape key
    receiptSearchInput.addEventListener('keydown', function(e) {
        if (e.key === 'Escape') {
            this.value = '';
            filterPaymentsByReceipt('');
        }
    });
}

// Filter payments by receipt number or file name
function filterPaymentsByReceipt(searchTerm) {
    if (!searchTerm || searchTerm === '') {
        // Show all payments if search is empty
        renderPaymentsTable(allPayments);
        return;
    }
    
    const filteredPayments = allPayments.filter(payment => {
        // Search in receipt number
        const receiptNumber = payment.receiptNumber || '';
        if (receiptNumber.toLowerCase().includes(searchTerm)) {
            return true;
        }
        
        // Search in receipt file names
        if (payment.receiptFiles && Array.isArray(payment.receiptFiles)) {
            const hasMatchingFile = payment.receiptFiles.some(rf => {
                const fileName = (rf.fileName || rf.file_name || '').toLowerCase();
                return fileName.includes(searchTerm);
            });
            if (hasMatchingFile) {
                return true;
            }
        }
        
        // Also search in legacy fileName field
        if (payment.fileName) {
            const fileName = payment.fileName.toLowerCase();
            if (fileName.includes(searchTerm)) {
                return true;
            }
        }
        
        return false;
    });
    
    renderPaymentsTable(filteredPayments);
}

