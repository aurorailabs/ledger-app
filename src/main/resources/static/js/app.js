// Global variables
let currentPage = 0;
let pageSize = 10;
let totalPages = 0;
let totalElements = 0;
let allPersonsData = []; // Store all persons for filtering
let searchTimeout = null;
let currentSearchTerm = '';

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    initializeSidebar();
    
    // Load data based on current page
    const path = window.location.pathname;
    if (path === '/' || path === '/index.html') {
        loadPersons();
        initializeSearch();
    } else if (path === '/add-person') {
        loadStates();
    } else if (path === '/add-payment') {
        loadPersonsForDropdown();
        initializeItemTypeHandler();
    }
});

// Sidebar functionality
function initializeSidebar() {
    const sidebarToggle = document.getElementById('sidebarToggle');
    const sidebar = document.getElementById('sidebar');
    
    if (sidebarToggle && sidebar) {
        sidebarToggle.addEventListener('click', function(e) {
            e.stopPropagation();
            sidebar.classList.toggle('collapsed');
            updateToggleIcon();
        });
        
        // Initialize toggle icon
        updateToggleIcon();
    }
}

// Update toggle button icon
function updateToggleIcon() {
    const sidebarToggle = document.getElementById('sidebarToggle');
    const sidebar = document.getElementById('sidebar');
    
    if (sidebarToggle && sidebar) {
        if (sidebar.classList.contains('collapsed')) {
            sidebarToggle.innerHTML = '&lt;';
            sidebarToggle.title = 'Show menu';
        } else {
            sidebarToggle.innerHTML = '&gt;';
            sidebarToggle.title = 'Hide menu';
        }
    }
}

// Show alert message
function showAlert(message, type = 'success') {
    const alertContainer = document.getElementById('alertContainer');
    if (!alertContainer) return;
    
    const alertClass = type === 'success' ? 'alert-success' : 'alert-error';
    alertContainer.innerHTML = `<div class="alert ${alertClass}">${message}</div>`;
    
    // Auto-hide after 5 seconds
    setTimeout(() => {
        alertContainer.innerHTML = '';
    }, 5000);
}

// Load persons for home page
async function loadPersons(searchTerm = '') {
    const loading = document.getElementById('loading');
    const table = document.getElementById('personsTable');
    const tableBody = document.getElementById('personsTableBody');
    const paginationContainer = document.getElementById('paginationContainer');
    
    if (loading) loading.style.display = 'block';
    if (table) table.style.display = 'none';
    if (paginationContainer) paginationContainer.style.display = 'none';
    
    try {
        let url;
        if (searchTerm && searchTerm.trim() !== '') {
            url = `/api/persons/search/summaries?q=${encodeURIComponent(searchTerm)}&page=${currentPage}&size=${pageSize}`;
        } else {
            url = `/api/persons/summaries?page=${currentPage}&size=${pageSize}`;
        }
        
        const response = await fetch(url);
        const data = await response.json();
        
        if (loading) loading.style.display = 'none';
        
        if (data.content && data.content.length > 0) {
            if (table) table.style.display = 'table';
            if (paginationContainer) paginationContainer.style.display = 'flex';
            
            totalPages = data.totalPages;
            totalElements = data.totalElements;
            
            // Store all persons data for filtering
            allPersonsData = data.content;
            
            renderPersonsTable(data.content);
            updatePaginationInfo();
        } else {
            if (tableBody) {
                const message = searchTerm ? `No persons found matching "${searchTerm}"` : 'No persons found. Add a person to get started.';
                tableBody.innerHTML = `<tr><td colspan="3" style="text-align: center; padding: 40px;">${message}</td></tr>`;
                if (table) table.style.display = 'table';
            }
        }
    } catch (error) {
        console.error('Error loading persons:', error);
        if (loading) loading.style.display = 'none';
        showAlert('Error loading persons. Please try again.', 'error');
    }
}

// Render persons table
function renderPersonsTable(persons) {
    const tableBody = document.getElementById('personsTableBody');
    if (!tableBody) return;
    
    tableBody.innerHTML = persons.map(person => {
        const personType = person.personType || 'N/A';
        const amount = person.amount ? formatCurrency(person.amount) : '₹0.00';
        const personNameLink = `<a href="/person/${person.personId}" class="person-name-link">${person.personName}</a>`;
        
        return `
            <tr>
                <td>${personNameLink}</td>
                <td>${personType}</td>
                <td>${amount}</td>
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

// Pagination functions
function loadPreviousPage() {
    if (currentPage > 0) {
        currentPage--;
        loadPersons(currentSearchTerm);
    }
}

function loadNextPage() {
    if (currentPage < totalPages - 1) {
        currentPage++;
        loadPersons(currentSearchTerm);
    }
}

function updatePaginationInfo() {
    const pageInfo = document.getElementById('pageInfo');
    const paginationInfo = document.getElementById('paginationInfo');
    const prevBtn = document.getElementById('prevBtn');
    const nextBtn = document.getElementById('nextBtn');
    const pageSizeSelect = document.getElementById('pageSizeSelect');
    
    if (pageInfo) {
        pageInfo.textContent = `Page ${currentPage + 1} of ${totalPages}`;
    }
    
    if (paginationInfo) {
        const start = currentPage * pageSize + 1;
        const end = Math.min((currentPage + 1) * pageSize, totalElements);
        paginationInfo.textContent = `Showing ${start} to ${end} of ${totalElements} entries`;
    }
    
    if (prevBtn) {
        prevBtn.disabled = currentPage === 0;
    }
    
    if (nextBtn) {
        nextBtn.disabled = currentPage >= totalPages - 1;
    }
    
    if (pageSizeSelect) {
        pageSizeSelect.value = pageSize;
        pageSizeSelect.addEventListener('change', function(e) {
            pageSize = parseInt(e.target.value);
            currentPage = 0;
            loadPersons(currentSearchTerm);
        });
    }
}

// Initialize search functionality
function initializeSearch() {
    const searchInput = document.getElementById('personSearch');
    const suggestionsDiv = document.getElementById('searchSuggestions');
    const clearBtn = document.getElementById('clearSearch');
    
    if (!searchInput || !suggestionsDiv) return;
    
    // Handle input typing with debounce
    searchInput.addEventListener('input', function() {
        const searchTerm = this.value.trim();
        
        // Clear previous timeout
        if (searchTimeout) {
            clearTimeout(searchTimeout);
        }
        
        // Show/hide clear button
        if (clearBtn) {
            clearBtn.style.display = searchTerm ? 'block' : 'none';
        }
        
        if (searchTerm.length >= 1) {
            // Debounce: wait 300ms before searching
            searchTimeout = setTimeout(() => {
                searchPersonNames(searchTerm);
            }, 300);
        } else {
            // Clear suggestions and reset to all persons
            suggestionsDiv.innerHTML = '';
            suggestionsDiv.style.display = 'none';
            currentSearchTerm = '';
            currentPage = 0;
            loadPersons();
        }
    });
    
    // Handle clicking outside to close suggestions
    document.addEventListener('click', function(event) {
        if (!searchInput.contains(event.target) && !suggestionsDiv.contains(event.target)) {
            suggestionsDiv.style.display = 'none';
        }
    });
    
    // Handle Enter key
    searchInput.addEventListener('keydown', function(e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            const searchTerm = this.value.trim();
            if (searchTerm) {
                performSearch(searchTerm);
            }
        }
    });
}

// Search person names for autocomplete
async function searchPersonNames(searchTerm) {
    const suggestionsDiv = document.getElementById('searchSuggestions');
    if (!suggestionsDiv) return;
    
    try {
        const response = await fetch(`/api/persons/search/names?q=${encodeURIComponent(searchTerm)}`);
        const names = await response.json();
        
        if (names && names.length > 0) {
            suggestionsDiv.innerHTML = names.map(name => 
                `<div class="suggestion-item" onclick="selectSuggestion('${name.replace(/'/g, "\\'")}')">${highlightMatch(name, searchTerm)}</div>`
            ).join('');
            suggestionsDiv.style.display = 'block';
        } else {
            suggestionsDiv.innerHTML = '<div class="suggestion-item no-results">No matching persons found</div>';
            suggestionsDiv.style.display = 'block';
        }
    } catch (error) {
        console.error('Error searching person names:', error);
        suggestionsDiv.style.display = 'none';
    }
}

// Highlight matching text in suggestions
function highlightMatch(text, searchTerm) {
    if (!searchTerm) return text;
    const regex = new RegExp(`(${searchTerm})`, 'gi');
    return text.replace(regex, '<strong>$1</strong>');
}

// Select a suggestion and perform search
function selectSuggestion(personName) {
    const searchInput = document.getElementById('personSearch');
    const suggestionsDiv = document.getElementById('searchSuggestions');
    
    if (searchInput) {
        searchInput.value = personName;
    }
    if (suggestionsDiv) {
        suggestionsDiv.style.display = 'none';
    }
    
    performSearch(personName);
}

// Perform search and update table
function performSearch(searchTerm) {
    currentSearchTerm = searchTerm;
    currentPage = 0;
    loadPersons(searchTerm);
}

// Clear search
function clearSearch() {
    const searchInput = document.getElementById('personSearch');
    const suggestionsDiv = document.getElementById('searchSuggestions');
    const clearBtn = document.getElementById('clearSearch');
    
    if (searchInput) {
        searchInput.value = '';
    }
    if (suggestionsDiv) {
        suggestionsDiv.innerHTML = '';
        suggestionsDiv.style.display = 'none';
    }
    if (clearBtn) {
        clearBtn.style.display = 'none';
    }
    
    currentSearchTerm = '';
    currentPage = 0;
    loadPersons();
}

// Load persons for dropdown in add payment form
async function loadPersonsForDropdown() {
    const personSelect = document.getElementById('personId');
    if (!personSelect) return;
    
    try {
        const response = await fetch('/api/persons');
        const persons = await response.json();
        
        personSelect.innerHTML = '<option value="">Select Person</option>';
        persons.forEach(person => {
            const option = document.createElement('option');
            option.value = person.id;
            option.textContent = person.name;
            personSelect.appendChild(option);
        });
    } catch (error) {
        console.error('Error loading persons:', error);
        showAlert('Error loading persons. Please try again.', 'error');
    }
}

// Load states for dropdown
async function loadStates() {
    const stateSelect = document.getElementById('state');
    if (!stateSelect) return;
    
    try {
        const response = await fetch('/api/persons/metadata/states');
        const states = await response.json();
        
        stateSelect.innerHTML = '<option value="">Select State</option>';
        states.forEach(state => {
            const option = document.createElement('option');
            option.value = state;
            option.textContent = state;
            stateSelect.appendChild(option);
        });
        
        // Add event listener for state change
        stateSelect.addEventListener('change', function() {
            loadDistrictsByState(this.value);
        });
    } catch (error) {
        console.error('Error loading states:', error);
    }
}

// Load districts by state
async function loadDistrictsByState(state) {
    const districtSelect = document.getElementById('district');
    if (!districtSelect || !state) {
        if (districtSelect) {
            districtSelect.innerHTML = '<option value="">Select District</option>';
        }
        return;
    }
    
    try {
        const response = await fetch(`/api/persons/metadata/districts?state=${encodeURIComponent(state)}`);
        const districts = await response.json();
        
        districtSelect.innerHTML = '<option value="">Select District</option>';
        districts.forEach(district => {
            const option = document.createElement('option');
            option.value = district;
            option.textContent = district;
            districtSelect.appendChild(option);
        });
    } catch (error) {
        console.error('Error loading districts:', error);
        if (districtSelect) {
            districtSelect.innerHTML = '<option value="">Select District</option>';
        }
    }
}

// Submit person form
async function submitPersonForm(event) {
    event.preventDefault();
    
    const formData = {
        name: document.getElementById('name').value,
        type: document.getElementById('type').value,
        street: document.getElementById('street').value,
        houseNumber: document.getElementById('houseNumber').value,
        nearbyLocation: document.getElementById('nearbyLocation').value,
        mandal: document.getElementById('mandal').value,
        district: document.getElementById('district').value,
        state: document.getElementById('state').value,
        pinCode: document.getElementById('pinCode').value,
        country: document.getElementById('country').value
    };
    
    try {
        const response = await fetch('/api/persons', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(formData)
        });
        
        if (response.ok) {
            showAlert('Person added successfully!', 'success');
            document.getElementById('personForm').reset();
            setTimeout(() => {
                window.location.href = '/';
            }, 1500);
        } else {
            showAlert('Error adding person. Please try again.', 'error');
        }
    } catch (error) {
        console.error('Error submitting form:', error);
        showAlert('Error adding person. Please try again.', 'error');
    }
}

// Toggle grams field visibility based on item type
function toggleGramsField() {
    const itemTypeSelect = document.getElementById('itemType');
    const gramsGroup = document.getElementById('gramsGroup');
    const gramsInput = document.getElementById('grams');
    
    if (itemTypeSelect && gramsGroup && gramsInput) {
        const itemType = itemTypeSelect.value;
        if (itemType === 'GOLD' || itemType === 'SILVER') {
            gramsGroup.style.display = 'block';
            gramsInput.required = true;
        } else {
            gramsGroup.style.display = 'none';
            gramsInput.required = false;
            gramsInput.value = '';
        }
    }
}

// Initialize item type handler
function initializeItemTypeHandler() {
    const itemTypeSelect = document.getElementById('itemType');
    if (itemTypeSelect) {
        // Check initial value in case page is reloaded with a value
        toggleGramsField();
    }
}

// Submit payment form
async function submitPaymentForm(event) {
    event.preventDefault();
    
    // Validate required fields before creating FormData
    const itemTypeSelect = document.getElementById('itemType');
    if (!itemTypeSelect) {
        showAlert('Item Type field not found. Please refresh the page.', 'error');
        return false;
    }
    
    const itemTypeValue = itemTypeSelect.value ? itemTypeSelect.value.trim() : '';
    if (itemTypeValue === '') {
        showAlert('Please select an Item Type', 'error');
        itemTypeSelect.focus();
        return false;
    }
    
    // Validate grams if GOLD or SILVER is selected
    if (itemTypeValue === 'GOLD' || itemTypeValue === 'SILVER') {
        const gramsInput = document.getElementById('grams');
        if (!gramsInput || !gramsInput.value || parseFloat(gramsInput.value) <= 0) {
            showAlert('Please enter grams for ' + itemTypeValue, 'error');
            if (gramsInput) gramsInput.focus();
            return false;
        }
    }
    
    const formData = new FormData();
    formData.append('personId', document.getElementById('personId').value);
    formData.append('type', document.getElementById('paymentType').value);
    formData.append('amount', document.getElementById('amount').value);
    
    // Always append itemType (required field, validated above to ensure it's not empty)
    formData.append('itemType', itemTypeValue);
    console.log('=== Frontend Debug ===');
    console.log('✓ Item Type selected: "' + itemTypeValue + '"');
    console.log('✓ FormData itemType appended: "' + itemTypeValue + '"');
    
    // Append grams if GOLD or SILVER is selected
    if (itemTypeValue === 'GOLD' || itemTypeValue === 'SILVER') {
        const gramsInput = document.getElementById('grams');
        if (gramsInput && gramsInput.value) {
            formData.append('grams', gramsInput.value);
            console.log('✓ Grams appended: "' + gramsInput.value + '"');
        }
    }
    
    // Append itemImage if selected
    const itemImageInput = document.getElementById('itemImage');
    console.log('Item Image input element:', itemImageInput);
    if (itemImageInput && itemImageInput.files && itemImageInput.files.length > 0) {
        console.log('Item Image file selected:', itemImageInput.files[0].name);
        console.log('Item Image file size:', itemImageInput.files[0].size);
        formData.append('itemImage', itemImageInput.files[0]);
    } else {
        console.log('No item image selected or file input not found');
    }
    
    const fileInput = document.getElementById('file');
    if (fileInput.files.length > 0) {
        formData.append('file', fileInput.files[0]);
    }
    
    // Debug: Log all form data keys
    console.log('=== FormData Summary ===');
    for (let pair of formData.entries()) {
        if (pair[1] instanceof File) {
            console.log('  ' + pair[0] + ': [File] ' + pair[1].name + ' (' + pair[1].size + ' bytes, type: ' + pair[1].type + ')');
        } else {
            console.log('  ' + pair[0] + ': "' + pair[1] + '" (length: ' + pair[1].length + ')');
        }
    }
    console.log('=== End FormData Summary ===');
    
    try {
        const response = await fetch('/api/payments', {
            method: 'POST',
            body: formData
        });
        
        if (response.ok) {
            showAlert('Payment added successfully!', 'success');
            document.getElementById('paymentForm').reset();
            setTimeout(() => {
                window.location.href = '/';
            }, 1500);
        } else {
            showAlert('Error adding payment. Please try again.', 'error');
        }
    } catch (error) {
        console.error('Error submitting form:', error);
        showAlert('Error adding payment. Please try again.', 'error');
    }
}

// Download file for a person
async function downloadFile(personId) {
    try {
        const response = await fetch(`/api/payments/person/${personId}/latest-file`);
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
            showAlert('File not found for this person.', 'error');
        }
    } catch (error) {
        console.error('Error downloading file:', error);
        showAlert('Error downloading file. Please try again.', 'error');
    }
}

