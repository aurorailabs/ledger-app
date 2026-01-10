// Global variables
let currentPersonId = null;
let currentFromDate = null;
let currentToDate = null;
let currentStatus = null;
let currentReceiptFilter = null;
let allPaymentsData = []; // Store all payments for filtering
let historySearchTimeout = null; // Renamed to avoid conflict with app.js searchTimeout

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    initializePersonSearch();
    
    // Set default dates (from date = 30 days ago, to date = today)
    const today = new Date();
    const thirtyDaysAgo = new Date();
    thirtyDaysAgo.setDate(today.getDate() - 30);
    
    document.getElementById('toDate').value = today.toISOString().split('T')[0];
    document.getElementById('fromDate').value = thirtyDaysAgo.toISOString().split('T')[0];
});

// Initialize person search autocomplete
function initializePersonSearch() {
    const searchInput = document.getElementById('personNameSearch');
    const suggestionsDiv = document.getElementById('personSuggestions');
    
    if (!searchInput) {
        console.error('personNameSearch input not found');
        return;
    }
    if (!suggestionsDiv) {
        console.error('personSuggestions div not found');
        return;
    }
    
    console.log('Initializing person search autocomplete');
    
    // Handle input typing with debounce
    searchInput.addEventListener('input', function() {
        const searchTerm = this.value.trim();
        console.log('Input changed, search term:', searchTerm);
        
        // Clear previous timeout
        if (historySearchTimeout) {
            clearTimeout(historySearchTimeout);
        }
        
        // Clear selected person ID when typing (but allow empty for "all persons")
        const personIdInput = document.getElementById('selectedPersonId');
        if (personIdInput) {
            personIdInput.value = '';
        }
        currentPersonId = null;
        
        // Show suggestions only if user is typing (length >= 1)
        if (searchTerm.length >= 1) {
            // Debounce: wait 300ms before searching
            historySearchTimeout = setTimeout(() => {
                console.log('Triggering search for:', searchTerm);
                searchPersonNames(searchTerm);
            }, 300);
        } else {
            suggestionsDiv.innerHTML = '';
            suggestionsDiv.style.display = 'none';
        }
    });
    
    // Handle clicking outside to close suggestions (same as home page)
    document.addEventListener('click', function(event) {
        if (!searchInput.contains(event.target) && !suggestionsDiv.contains(event.target)) {
            suggestionsDiv.style.display = 'none';
        }
    });
}

// Search person names for autocomplete (following home page pattern)
async function searchPersonNames(searchTerm) {
    const suggestionsDiv = document.getElementById('personSuggestions');
    if (!suggestionsDiv) {
        console.error('personSuggestions div not found in searchPersonNames');
        return;
    }
    
    console.log('Searching for person names:', searchTerm);
    
    try {
        // Use the filter endpoint which is more reliable and case-insensitive
        const response = await fetch(`/api/persons/summaries/filter?page=0&size=1000&name=${encodeURIComponent(searchTerm)}`);
        if (!response.ok) {
            throw new Error('Failed to fetch person names');
        }
        const data = await response.json();
        const persons = data.content || [];
        console.log('Found persons:', persons.length, 'for search term:', searchTerm);
        
        if (persons && persons.length > 0) {
            suggestionsDiv.innerHTML = persons.map(person => {
                const personId = person.personId || '';
                const personName = person.personName || '';
                console.log('Person:', personName, 'ID:', personId);
                
                if (!personId) {
                    console.warn('No person ID found for person:', person);
                }
                
                // Use onclick pattern like home page, but pass both ID and name
                // Escape single quotes properly
                const escapedName = personName.replace(/'/g, "\\'").replace(/"/g, '&quot;');
                return `<div class="suggestion-item" onclick="selectPersonForHistory('${personId}', '${escapedName}')">${highlightMatch(personName, searchTerm)}</div>`;
            }).join('');
            suggestionsDiv.style.display = 'block';
            console.log('Suggestions displayed, count:', persons.length);
        } else {
            suggestionsDiv.innerHTML = '<div class="suggestion-item no-results">No matching persons found</div>';
            suggestionsDiv.style.display = 'block';
        }
    } catch (error) {
        console.error('Error searching person names:', error);
        suggestionsDiv.innerHTML = '<div class="suggestion-item no-results">Error loading suggestions</div>';
        suggestionsDiv.style.display = 'block';
    }
}

// Highlight matching text in suggestions
function highlightMatch(text, searchTerm) {
    if (!searchTerm) return text;
    const regex = new RegExp(`(${searchTerm})`, 'gi');
    return text.replace(regex, '<strong>$1</strong>');
}

// Select a person from suggestions (global function like home page)
function selectPersonForHistory(personId, personName) {
    console.log('selectPersonForHistory called:', { personId, personName });
    const searchInput = document.getElementById('personNameSearch');
    const suggestionsDiv = document.getElementById('personSuggestions');
    const personIdInput = document.getElementById('selectedPersonId');
    
    if (searchInput) {
        searchInput.value = personName;
    }
    if (personIdInput) {
        personIdInput.value = personId;
        currentPersonId = personId;
        console.log('Person ID set to:', personId);
    } else {
        console.error('selectedPersonId input not found!');
    }
    if (suggestionsDiv) {
        suggestionsDiv.style.display = 'none';
    }
}

// Get history
async function getHistory(event) {
    event.preventDefault();
    
    const personIdInput = document.getElementById('selectedPersonId');
    const personNameInput = document.getElementById('personNameSearch');
    const personId = personIdInput ? personIdInput.value : null;
    const personName = personNameInput ? personNameInput.value.trim() : '';
    const fromDate = document.getElementById('fromDate').value;
    const toDate = document.getElementById('toDate').value;
    const statusFilter = document.getElementById('statusFilter') ? document.getElementById('statusFilter').value : '';
    const receiptFilter = document.getElementById('receiptFilter') ? document.getElementById('receiptFilter').value.trim() : '';
    
    // If person name is provided, validate that a person was selected
    if (personName && personName !== '') {
    if (!personId || personId.trim() === '') {
        showAlert('Please select a person from the suggestions', 'error');
        return;
    }
    
    // Validate personId is a number
    const personIdNum = parseInt(personId);
    if (isNaN(personIdNum) || personIdNum <= 0) {
        showAlert('Invalid person selected. Please select a person from the suggestions', 'error');
        return;
        }
    }
    
    if (!fromDate || !toDate) {
        showAlert('Please select both from date and to date', 'error');
        return;
    }
    
    // Validate date format (YYYY-MM-DD)
    const dateRegex = /^\d{4}-\d{2}-\d{2}$/;
    if (!dateRegex.test(fromDate) || !dateRegex.test(toDate)) {
        console.error('Invalid date format. fromDate:', fromDate, 'toDate:', toDate);
        showAlert('Invalid date format. Please use YYYY-MM-DD format', 'error');
        return;
    }
    
    // Validate date range
    const fromDateObj = new Date(fromDate);
    const toDateObj = new Date(toDate);
    const today = new Date();
    today.setHours(23, 59, 59, 999); // End of today
    
    if (fromDateObj > toDateObj) {
        showAlert('From date cannot be greater than to date', 'error');
        return;
    }
    
    // Validate that dates are not in the future
    if (fromDateObj > today) {
        showAlert('From date cannot be in the future', 'error');
        return;
    }
    
    if (toDateObj > today) {
        showAlert('To date cannot be in the future', 'error');
        return;
    }
    
    // Store current filter values (personId can be null for "all persons")
    currentPersonId = personId && personId.trim() !== '' ? personId : null;
    currentFromDate = fromDate;
    currentToDate = toDate;
    // Store status only if it's not empty (empty string means "All")
    currentStatus = statusFilter && statusFilter.trim() !== '' ? statusFilter.trim() : null;
    // Store receipt filter
    currentReceiptFilter = receiptFilter && receiptFilter.trim() !== '' ? receiptFilter.trim() : null;
    
    const loading = document.getElementById('loading');
    const table = document.getElementById('paymentsTable');
    const tableBody = document.getElementById('paymentsTableBody');
    const resultsSection = document.getElementById('resultsSection');
    const summaryCards = document.getElementById('summaryCards');
    
    if (loading) loading.style.display = 'block';
    if (table) table.style.display = 'none';
    if (summaryCards) summaryCards.style.display = 'none';
    
    try {
        // Build URL based on whether person is selected or not
        let url;
        if (personId && personId.trim() !== '') {
            // Person-specific query
            url = `/api/payments/person/${personId}/history?fromDate=${fromDate}&toDate=${toDate}`;
        } else {
            // All persons query
            url = `/api/payments/history?fromDate=${fromDate}&toDate=${toDate}`;
        }
        
        // Add status filter only if not empty (empty string means "All")
        if (statusFilter && statusFilter.trim() !== '') {
            url += `&status=${encodeURIComponent(statusFilter.trim())}`;
        }
        
        const response = await fetch(url);
        console.log('Response status:', response.status, response.statusText);
        
        if (!response.ok) {
            const errorText = await response.text();
            console.error('Error response:', errorText);
            throw new Error(`Failed to load payment history: ${response.status} ${response.statusText}`);
        }
        
        const data = await response.json();
        console.log('Payment history data received:', data);
        console.log('Full data object:', JSON.stringify(data, null, 2));
        console.log('Payments count:', data.payments ? data.payments.length : 0);
        if (data.payments && data.payments.length > 0) {
            console.log('First payment sample:', data.payments[0]);
        }
        
        if (loading) loading.style.display = 'none';
        if (resultsSection) resultsSection.style.display = 'block';
        
        // Check if payments array exists and has items
        if (data && data.payments && Array.isArray(data.payments) && data.payments.length > 0) {
            // Store all payments for filtering
            allPaymentsData = data.payments;
            
            // Filter by receipt number if provided
            let filteredPayments = allPaymentsData;
            if (currentReceiptFilter) {
                const receiptFilterUpper = currentReceiptFilter.toUpperCase();
                filteredPayments = allPaymentsData.filter(payment => {
                    const receiptNumber = payment.receiptNumber || '';
                    return receiptNumber.toUpperCase().startsWith(receiptFilterUpper);
                });
                console.log(`Filtered ${allPaymentsData.length} payments to ${filteredPayments.length} payments matching receipt filter: ${currentReceiptFilter}`);
            }
            
            console.log('Rendering table with', filteredPayments.length, 'payments');
            if (table) table.style.display = 'table';
            if (summaryCards) summaryCards.style.display = 'flex';
            
            // Update summary cards based on the SAME filtered list shown in the table
            updateSummaryCardsFromPayments(filteredPayments);
            
            // Render payments table with filtered payments
            renderPaymentsTable(filteredPayments);
        } else {
            console.warn('No payments found or payments array is empty/invalid');
            console.log('Data structure:', {
                hasData: !!data,
                hasPayments: !!(data && data.payments),
                isArray: data && data.payments && Array.isArray(data.payments),
                length: data && data.payments ? data.payments.length : 'N/A',
                personName: data ? data.personName : 'N/A',
                fromDate: data ? data.fromDate : 'N/A',
                toDate: data ? data.toDate : 'N/A'
            });
            if (tableBody) {
                const message = data && data.personName 
                    ? `No payments found for ${data.personName} in the selected date range (${fromDate} to ${toDate}). Please try expanding the date range.`
                    : 'No payments found for the selected date range. Please try expanding the date range.';
                tableBody.innerHTML = `<tr><td colspan="13" style="text-align: center; padding: 40px;">${message}</td></tr>`;
                if (table) table.style.display = 'table';
            }
            // Still show summary cards even if no payments
            if (summaryCards) summaryCards.style.display = 'flex';
            updateSummaryCardsFromPayments([]);
        }
    } catch (error) {
        console.error('Error loading payment history:', error);
        if (loading) loading.style.display = 'none';
        showAlert('Error loading payment history. Please try again.', 'error');
    }
}

// Update summary cards
function updateSummaryCards(data) {
    const totalCredits = data.totalCredits || 0;
    const totalDebits = data.totalDebits || 0;
    const balance = data.balance || 0;
    const creditCount = data.creditCount || 0;
    const debitCount = data.debitCount || 0;
    
    // Handle gold and silver balance - they might be BigDecimal objects or strings from API
    const goldBalance = data.goldBalance != null ? data.goldBalance : 0;
    // SILVER - Commented out
    // const silverBalance = data.silverBalance != null ? data.silverBalance : 0;
    const goldCount = data.goldCount || 0;
    // SILVER - Commented out
    // const silverCount = data.silverCount || 0;
    
    // Total Credits and Total Debits - Commented out
    // document.getElementById('totalCredits').textContent = formatCurrency(totalCredits);
    // document.getElementById('totalDebits').textContent = formatCurrency(totalDebits);
    document.getElementById('balance').textContent = formatCurrency(balance);
    // document.getElementById('creditCount').textContent = `${creditCount} transaction${creditCount !== 1 ? 's' : ''}`;
    // document.getElementById('debitCount').textContent = `${debitCount} transaction${debitCount !== 1 ? 's' : ''}`;
    
    // Update gold and silver balance
    const goldBalanceEl = document.getElementById('goldBalance');
    if (goldBalanceEl) {
        goldBalanceEl.textContent = formatGramsValue(goldBalance);
    }
    
    const goldCountEl = document.getElementById('goldCount');
    if (goldCountEl) {
        goldCountEl.textContent = `${goldCount} transaction${goldCount !== 1 ? 's' : ''}`;
    }
    
    // SILVER - Commented out
    // const silverBalanceEl = document.getElementById('silverBalance');
    // if (silverBalanceEl) {
    //     silverBalanceEl.textContent = formatGramsValue(silverBalance);
    // }
    // 
    // const silverCountEl = document.getElementById('silverCount');
    // if (silverCountEl) {
    //     silverCountEl.textContent = `${silverCount} transaction${silverCount !== 1 ? 's' : ''}`;
    // }
}

// Update summary cards based on payments currently displayed (after filters)
function updateSummaryCardsFromPayments(payments) {
    const safePayments = Array.isArray(payments) ? payments : [];

    // Net balance for the displayed rows: sum(CREDIT amount) - sum(DEBIT amount)
    let netBalance = 0;

    // Gold balance for the displayed rows: sum(CREDIT grams) - sum(DEBIT grams) for GOLD rows
    let goldBalance = 0;
    let goldCount = 0;

    safePayments.forEach(p => {
        const typeRaw = p.type || p.payment_type || '';
        const paymentType = String(typeRaw).toUpperCase();

        const amountNum = p.amount != null && p.amount !== '' ? parseFloat(p.amount) : 0;
        if (!isNaN(amountNum) && (paymentType === 'CREDIT' || paymentType === 'DEBIT')) {
            netBalance += paymentType === 'CREDIT' ? amountNum : -amountNum;
        }

        const itemTypeRaw = p.itemType || p.item_type || '';
        const itemType = String(itemTypeRaw).toUpperCase();
        if (itemType === 'GOLD') {
            const gramsNum = p.grams != null && p.grams !== '' ? parseFloat(p.grams) : 0;
            if (!isNaN(gramsNum) && gramsNum !== 0 && (paymentType === 'CREDIT' || paymentType === 'DEBIT')) {
                goldBalance += paymentType === 'CREDIT' ? gramsNum : -gramsNum;
                goldCount += 1;
            } else if ((paymentType === 'CREDIT' || paymentType === 'DEBIT') && !isNaN(gramsNum)) {
                // Count GOLD transactions even if grams is 0, to match "transactions" wording
                goldCount += 1;
            }
        }
    });

    const balanceEl = document.getElementById('balance');
    if (balanceEl) balanceEl.textContent = formatCurrency(netBalance);

    const goldBalanceEl = document.getElementById('goldBalance');
    if (goldBalanceEl) goldBalanceEl.textContent = formatGramsValue(goldBalance);

    const goldCountEl = document.getElementById('goldCount');
    if (goldCountEl) goldCountEl.textContent = `${goldCount} transaction${goldCount !== 1 ? 's' : ''}`;
}

// Render payments table
function renderPaymentsTable(payments) {
    const tableBody = document.getElementById('paymentsTableBody');
    if (!tableBody) {
        console.error('paymentsTableBody element not found!');
        return;
    }
    
    if (!payments || !Array.isArray(payments)) {
        console.error('Invalid payments data:', payments);
        tableBody.innerHTML = '<tr><td colspan="13" style="text-align: center; padding: 40px;">Invalid payment data received.</td></tr>';
        return;
    }
    
    console.log('Rendering payments table with', payments.length, 'payments');
    if (payments.length > 0) {
        console.log('Sample payment:', payments[0]);
        console.log('Sample payment keys:', Object.keys(payments[0]));
    }
    
    if (payments.length === 0) {
                tableBody.innerHTML = '<tr><td colspan="13" style="text-align: center; padding: 40px;">No payments found for the selected date range.</td></tr>';
        return;
    }
    
    tableBody.innerHTML = payments.map((payment, index) => {
        try {
        const paymentId = formatPaymentId(payment.id);
            const personName = payment.personName || payment.person_name || 'N/A';
            const phoneNumber = payment.phoneNumber || payment.phone_number || 'N/A';
            const dateTime = formatDate(payment.transactionDate || payment.transaction_date);
            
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
            
            const paymentType = payment.type || payment.payment_type || 'N/A';
            const amount = payment.amount ? formatCurrency(payment.amount) : '₹0.00';
            
            // Determine debit and credit amounts based on payment type
            const debitAmount = (paymentType === 'DEBIT') ? amount : '-';
            const creditAmount = (paymentType === 'CREDIT') ? amount : '-';
            
            // Get status
            const status = payment.status && payment.status.trim() !== '' ? payment.status : '-';
            
            // Handle note1 - show from DB or default to '-'
            const note1 = payment.note1 && payment.note1.trim() !== '' ? payment.note1 : '-';
            
            // Handle receipt files - show download links separated by commas
            let receiptFiles = 'N/A';
            let receiptFilesArray = null;
            if (payment.receiptFiles && Array.isArray(payment.receiptFiles) && payment.receiptFiles.length > 0) {
                receiptFilesArray = payment.receiptFiles;
            } else if (payment.receipt_files && Array.isArray(payment.receipt_files) && payment.receipt_files.length > 0) {
                receiptFilesArray = payment.receipt_files;
            }
            
            if (receiptFilesArray && receiptFilesArray.length > 0) {
                const receiptFileLinks = receiptFilesArray
                    .filter(rf => rf != null && (rf.fileName || rf.file_name))
                    .map((rf) => {
                        const fileName = (rf.fileName || rf.file_name || 'File').replace(/</g, '&lt;').replace(/>/g, '&gt;');
                        const fileId = rf.id || rf.receiptFileId || rf.receipt_file_id;
                        if (fileId) {
                            return `<a href="#" class="file-link" onclick="downloadReceiptFile(${fileId}, event); return false;" style="color: #3498db; text-decoration: underline; cursor: pointer; white-space: nowrap;">${fileName}</a>`;
                        }
                        return fileName;
                    })
                    .filter(link => link && link.trim() !== '');
                
                if (receiptFileLinks.length > 0) {
                    receiptFiles = receiptFileLinks.join(', ');
                }
            } else if (payment.fileName) {
                // Fallback to old single file if receiptFiles not available
                const fileName = payment.fileName.replace(/</g, '&lt;').replace(/>/g, '&gt;');
                receiptFiles = `<a href="#" class="file-link" onclick="downloadPaymentFile(${payment.id}, event); return false;" style="color: #3498db; text-decoration: underline; cursor: pointer;">${fileName}</a>`;
            }
            
            // Calculate gold grams - only for GOLD item type
            let goldGrams = '0.000';
            const itemType = payment.itemType || payment.item_type;
            if (itemType && itemType.toUpperCase() === 'GOLD' && payment.grams != null) {
                const numGrams = typeof payment.grams === 'number' ? payment.grams : parseFloat(payment.grams);
                if (!isNaN(numGrams)) {
                    goldGrams = formatGramsValue(numGrams);
                }
            }
            
            // Gold Type - show CREDIT/DEBIT only for GOLD items
            let goldPaymentType = '-';
            if (itemType && itemType.toUpperCase() === 'GOLD') {
                goldPaymentType = paymentType === 'CREDIT' ? 'CREDIT' : (paymentType === 'DEBIT' ? 'DEBIT' : '-');
            }
        
        return `
            <tr>
                    <td style="text-align: center;">${paymentId}</td>
                    <td>${personName}</td>
                    <td>${phoneNumber}</td>
                <td>${dateTime}</td>
                    <td>${paymentDateDisplay}</td>
                    <td style="text-align: center;">${receiptNumber}</td>
                    <td style="text-align: right;">${debitAmount}</td>
                    <td style="text-align: right;">${creditAmount}</td>
                    <td style="text-align: right;">${goldGrams}</td>
                    <td style="text-align: center;">${goldPaymentType}</td>
                    <td style="text-align: center;">${status}</td>
                    <td>${note1}</td>
                    <td style="word-wrap: break-word; max-width: 300px;">${receiptFiles}</td>
                </tr>
            `;
        } catch (error) {
            console.error('Error rendering payment at index', index, ':', error, payment);
            return `
                <tr>
                    <td colspan="13" style="text-align: center; color: red;">Error rendering payment: ${error.message}</td>
            </tr>
        `;
        }
    }).join('');
    
    console.log('Table rendered successfully');
}

// Format currency
function formatCurrency(amount) {
    return new Intl.NumberFormat('en-IN', {
        style: 'currency',
        currency: 'INR'
    }).format(amount);
}

// Format grams value (without "grams" text)
function formatGramsValue(grams) {
    // Convert to number if it's a string or other type (BigDecimal from API)
    let numGrams = grams;
    if (grams != null && typeof grams !== 'number') {
        numGrams = parseFloat(grams);
        if (isNaN(numGrams)) numGrams = 0;
    }
    
    if (numGrams == null || numGrams === 0) return '0.000';
    
    return new Intl.NumberFormat('en-IN', {
        minimumFractionDigits: 3,
        maximumFractionDigits: 3
    }).format(numGrams);
}

// Format grams (with "grams" text for table display)
function formatGrams(grams) {
    if (!grams || grams === 0) return '0.000 grams';
    return new Intl.NumberFormat('en-IN', {
        minimumFractionDigits: 3,
        maximumFractionDigits: 3
    }).format(grams) + ' grams';
}

// Format payment ID as 6-digit sequence
function formatPaymentId(paymentId) {
    if (!paymentId) return 'N/A';
    return String(paymentId).padStart(6, '0');
}

// Format date
function formatDate(dateString) {
    if (!dateString) return 'N/A';
    try {
        const date = new Date(dateString);
        if (isNaN(date.getTime())) return 'N/A';
        return new Intl.DateTimeFormat('en-US', {
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit',
            hour12: false
        }).format(date);
    } catch (error) {
        return 'N/A';
    }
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

// Download PDF
function downloadPDF() {
    if (!currentFromDate || !currentToDate) {
        showAlert('Please get the history first', 'error');
        return;
    }
    
    let url;
    if (currentPersonId && currentPersonId.trim() !== '') {
        url = `/api/payments/person/${currentPersonId}/history/pdf?fromDate=${currentFromDate}&toDate=${currentToDate}`;
    } else {
        url = `/api/payments/history/pdf?fromDate=${currentFromDate}&toDate=${currentToDate}`;
    }
    
    if (currentStatus && currentStatus.trim() !== '') {
        url += `&status=${encodeURIComponent(currentStatus.trim())}`;
    }
    
    // Open in new window - user can print to PDF from browser
    const link = document.createElement('a');
    link.href = url;
    let filename = currentPersonId ? `payment_history_${currentPersonId}_${currentFromDate}_to_${currentToDate}` : `payment_history_all_${currentFromDate}_to_${currentToDate}`;
    if (currentStatus && currentStatus.trim() !== '') {
        filename += `_${currentStatus}`;
    }
    link.download = `${filename}.html`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
}

// Clear form
function clearForm() {
    document.getElementById('historyForm').reset();
    document.getElementById('selectedPersonId').value = '';
    document.getElementById('resultsSection').style.display = 'none';
    currentPersonId = null;
    currentFromDate = null;
    currentToDate = null;
    currentStatus = null;
    currentReceiptFilter = null;
    allPaymentsData = [];
    
    // Reset dates to defaults
    const today = new Date();
    const thirtyDaysAgo = new Date();
    thirtyDaysAgo.setDate(today.getDate() - 30);
    
    document.getElementById('toDate').value = today.toISOString().split('T')[0];
    document.getElementById('fromDate').value = thirtyDaysAgo.toISOString().split('T')[0];
}

