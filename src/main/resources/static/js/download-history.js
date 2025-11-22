// Global variables
let currentPersonId = null;
let currentFromDate = null;
let currentToDate = null;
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
        
        // Clear selected person ID when typing
        const personIdInput = document.getElementById('selectedPersonId');
        if (personIdInput) {
            personIdInput.value = '';
        }
        currentPersonId = null;
        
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
        const response = await fetch(`/api/persons/search/names?q=${encodeURIComponent(searchTerm)}`);
        if (!response.ok) {
            throw new Error('Failed to fetch person names');
        }
        const names = await response.json();
        console.log('Found names:', names);
        
        if (names && names.length > 0) {
            // Fetch person IDs for the names (same as home page but we need IDs)
            const personsResponse = await fetch(`/api/persons`);
            if (!personsResponse.ok) {
                throw new Error('Failed to fetch persons');
            }
            const allPersons = await personsResponse.json();
            console.log('All persons:', allPersons);
            
            suggestionsDiv.innerHTML = names.map(name => {
                const person = allPersons.find(p => p.name === name);
                const personId = person ? person.id : '';
                // Use onclick pattern like home page, but pass both ID and name
                // Escape single quotes properly
                const escapedName = name.replace(/'/g, "\\'").replace(/"/g, '&quot;');
                return `<div class="suggestion-item" onclick="selectPersonForHistory('${personId}', '${escapedName}')">${highlightMatch(name, searchTerm)}</div>`;
            }).join('');
            suggestionsDiv.style.display = 'block';
            console.log('Suggestions displayed, count:', names.length);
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
    const searchInput = document.getElementById('personNameSearch');
    const suggestionsDiv = document.getElementById('personSuggestions');
    const personIdInput = document.getElementById('selectedPersonId');
    
    if (searchInput) {
        searchInput.value = personName;
    }
    if (personIdInput) {
        personIdInput.value = personId;
        currentPersonId = personId;
    }
    if (suggestionsDiv) {
        suggestionsDiv.style.display = 'none';
    }
}

// Get history
async function getHistory(event) {
    event.preventDefault();
    
    const personId = document.getElementById('selectedPersonId').value;
    const fromDate = document.getElementById('fromDate').value;
    const toDate = document.getElementById('toDate').value;
    
    if (!personId) {
        showAlert('Please select a person', 'error');
        return;
    }
    
    if (!fromDate || !toDate) {
        showAlert('Please select both from date and to date', 'error');
        return;
    }
    
    if (new Date(fromDate) > new Date(toDate)) {
        showAlert('From date cannot be greater than to date', 'error');
        return;
    }
    
    currentPersonId = personId;
    currentFromDate = fromDate;
    currentToDate = toDate;
    
    const loading = document.getElementById('loading');
    const table = document.getElementById('paymentsTable');
    const tableBody = document.getElementById('paymentsTableBody');
    const resultsSection = document.getElementById('resultsSection');
    const summaryCards = document.getElementById('summaryCards');
    
    if (loading) loading.style.display = 'block';
    if (table) table.style.display = 'none';
    if (summaryCards) summaryCards.style.display = 'none';
    
    try {
        const response = await fetch(`/api/payments/person/${personId}/history?fromDate=${fromDate}&toDate=${toDate}`);
        if (!response.ok) {
            throw new Error('Failed to load payment history');
        }
        
        const data = await response.json();
        
        if (loading) loading.style.display = 'none';
        if (resultsSection) resultsSection.style.display = 'block';
        
        if (data.payments && data.payments.length > 0) {
            if (table) table.style.display = 'table';
            if (summaryCards) summaryCards.style.display = 'flex';
            
            // Update summary cards
            updateSummaryCards(data);
            
            // Render payments table
            renderPaymentsTable(data.payments);
        } else {
            if (tableBody) {
                tableBody.innerHTML = '<tr><td colspan="8" style="text-align: center; padding: 40px;">No payments found for the selected date range.</td></tr>';
                if (table) table.style.display = 'table';
            }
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
    const silverBalance = data.silverBalance != null ? data.silverBalance : 0;
    const goldCount = data.goldCount || 0;
    const silverCount = data.silverCount || 0;
    
    document.getElementById('totalCredits').textContent = formatCurrency(totalCredits);
    document.getElementById('totalDebits').textContent = formatCurrency(totalDebits);
    document.getElementById('balance').textContent = formatCurrency(balance);
    document.getElementById('creditCount').textContent = `${creditCount} transaction${creditCount !== 1 ? 's' : ''}`;
    document.getElementById('debitCount').textContent = `${debitCount} transaction${debitCount !== 1 ? 's' : ''}`;
    
    // Update gold and silver balance
    const goldBalanceEl = document.getElementById('goldBalance');
    if (goldBalanceEl) {
        goldBalanceEl.textContent = formatGramsValue(goldBalance);
    }
    
    const goldCountEl = document.getElementById('goldCount');
    if (goldCountEl) {
        goldCountEl.textContent = `${goldCount} transaction${goldCount !== 1 ? 's' : ''}`;
    }
    
    const silverBalanceEl = document.getElementById('silverBalance');
    if (silverBalanceEl) {
        silverBalanceEl.textContent = formatGramsValue(silverBalance);
    }
    
    const silverCountEl = document.getElementById('silverCount');
    if (silverCountEl) {
        silverCountEl.textContent = `${silverCount} transaction${silverCount !== 1 ? 's' : ''}`;
    }
}

// Render payments table
function renderPaymentsTable(payments) {
    const tableBody = document.getElementById('paymentsTableBody');
    if (!tableBody) return;
    
    tableBody.innerHTML = payments.map(payment => {
        const paymentId = formatPaymentId(payment.id);
        const dateTime = formatDate(payment.transactionDate);
        const paymentType = payment.type || 'N/A';
        const amount = formatCurrency(payment.amount);
        const itemType = payment.itemType || 'N/A';
        const grams = payment.grams;
        // Show grams if it exists (including 0), otherwise show N/A
        let gramsDisplay = 'N/A';
        if (grams != null && grams !== undefined) {
            // Convert to number if needed
            const numGrams = typeof grams === 'number' ? grams : parseFloat(grams);
            if (!isNaN(numGrams)) {
                gramsDisplay = formatGrams(numGrams);
            }
        }
        const itemImage = payment.itemImageName ? 
            `<img src="/api/payments/${payment.id}/item-image" alt="Item Image" class="item-image-thumbnail" onclick="viewFullImage('/api/payments/${payment.id}/item-image')">` : 
            'N/A';
        const fileName = payment.fileName || 'N/A';
        const fileLink = payment.fileName ? 
            `<a href="/api/payments/${payment.id}/file" download="${payment.fileName.replace(/_$/, '')}">${fileName.replace(/_$/, '')}</a>` : 
            'N/A';
        
        return `
            <tr>
                <td>${paymentId}</td>
                <td>${dateTime}</td>
                <td>${paymentType}</td>
                <td>${amount}</td>
                <td>${itemType}</td>
                <td>${gramsDisplay}</td>
                <td>${itemImage}</td>
                <td>${fileLink}</td>
            </tr>
        `;
    }).join('');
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

// View full image
function viewFullImage(imageUrl) {
    window.open(imageUrl, '_blank');
}

// Download PDF
function downloadPDF() {
    if (!currentPersonId || !currentFromDate || !currentToDate) {
        showAlert('Please get the history first', 'error');
        return;
    }
    
    const url = `/api/payments/person/${currentPersonId}/history/pdf?fromDate=${currentFromDate}&toDate=${currentToDate}`;
    // Open in new window - user can print to PDF from browser
    const link = document.createElement('a');
    link.href = url;
    link.download = `payment_history_${currentPersonId}_${currentFromDate}_to_${currentToDate}.html`;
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
    
    // Reset dates to defaults
    const today = new Date();
    const thirtyDaysAgo = new Date();
    thirtyDaysAgo.setDate(today.getDate() - 30);
    
    document.getElementById('toDate').value = today.toISOString().split('T')[0];
    document.getElementById('fromDate').value = thirtyDaysAgo.toISOString().split('T')[0];
}

