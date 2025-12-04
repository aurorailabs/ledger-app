// Global variables
let currentPage = 0;
let pageSize = 10;
let totalPages = 0;
let totalElements = 0;
let allPersonsData = []; // Store all persons for filtering
let searchTimeout = null;
let currentSearchTerm = '';
let currentCitySearch = '';
let currentPhoneSearch = '';

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    initializeSidebar();
    
    // Load data based on current page
    const path = window.location.pathname;
    if (path === '/' || path === '/index.html') {
        loadPersons(); // Load all persons initially
        initializeSearch();
    } else if (path === '/add-person') {
        loadStates();
        loadCities();
    } else if (path === '/add-payment') {
        initializePersonSearchForPayment();
        initializeItemTypeHandler();
        initializeNote1Counter();
        initializeDatePicker();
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

// Load persons for home page with filters
async function loadPersons(nameSearch = '', citySearch = '', phoneSearch = '') {
    const loading = document.getElementById('loading');
    const table = document.getElementById('personsTable');
    const tableBody = document.getElementById('personsTableBody');
    const paginationContainer = document.getElementById('paginationContainer');
    
    if (loading) loading.style.display = 'block';
    if (table) table.style.display = 'none';
    if (paginationContainer) paginationContainer.style.display = 'none';
    
    try {
        // Build query parameters
        const params = new URLSearchParams();
        params.append('page', currentPage);
        params.append('size', pageSize);
        
        if (nameSearch && nameSearch.trim() !== '') {
            params.append('name', nameSearch.trim());
        }
        if (citySearch && citySearch.trim() !== '') {
            params.append('city', citySearch.trim());
        }
        if (phoneSearch && phoneSearch.trim() !== '') {
            params.append('phone', phoneSearch.trim());
        }
        
        const url = `/api/persons/summaries/filter?${params.toString()}`;
        console.log('Loading persons with filters:', { nameSearch, citySearch, phoneSearch, url });
        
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
                const hasFilters = (nameSearch && nameSearch.trim() !== '') || 
                                  (citySearch && citySearch.trim() !== '') || 
                                  (phoneSearch && phoneSearch.trim() !== '');
                const message = hasFilters 
                    ? 'No persons found matching the search criteria.' 
                    : 'No persons found. Add a person to get started.';
                tableBody.innerHTML = `<tr><td colspan="6" style="text-align: center; padding: 40px;">${message}</td></tr>`;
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
        const personNameLink = `<a href="/person/${person.personId}" class="person-name-link">${person.personName || 'N/A'}</a>`;
        const city = person.city || 'N/A';
        const personType = person.personType || 'N/A';
        const phoneNumber = person.phoneNumber || 'N/A';
        const amount = person.amount ? formatCurrency(person.amount) : '₹0.00';
        const goldBalance = person.goldBalance != null ? formatGramsValue(person.goldBalance) : '0.000';
        
        return `
            <tr>
                <td>${personNameLink}</td>
                <td>${city}</td>
                <td style="text-align: center;">${personType}</td>
                <td>${phoneNumber}</td>
                <td style="text-align: right;">${amount}</td>
                <td style="text-align: right;">${goldBalance}</td>
            </tr>
        `;
    }).join('');
}

// Format grams value (without "grams" text)
function formatGramsValue(grams) {
    if (grams == null || isNaN(grams)) return '0.000';
    return new Intl.NumberFormat('en-IN', {
        minimumFractionDigits: 3,
        maximumFractionDigits: 3
    }).format(grams);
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
        loadPersons(currentSearchTerm, currentCitySearch, currentPhoneSearch);
    }
}

function loadNextPage() {
    if (currentPage < totalPages - 1) {
        currentPage++;
        loadPersons(currentSearchTerm, currentCitySearch, currentPhoneSearch);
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
        // Remove existing event listeners by cloning
        const newSelect = pageSizeSelect.cloneNode(true);
        pageSizeSelect.parentNode.replaceChild(newSelect, pageSizeSelect);
        newSelect.addEventListener('change', function(e) {
            pageSize = parseInt(e.target.value);
            currentPage = 0;
            loadPersons(currentSearchTerm, currentCitySearch, currentPhoneSearch);
        });
    }
}

// Initialize search functionality
function initializeSearch() {
    const nameSearchInput = document.getElementById('personSearch');
    const citySearchInput = document.getElementById('citySearch');
    const phoneSearchInput = document.getElementById('phoneSearch');
    const suggestionsDiv = document.getElementById('searchSuggestions');
    const clearBtn = document.getElementById('clearSearch');
    
    if (!nameSearchInput) return;
    
    // Function to perform search with all filters
    const performFilteredSearch = () => {
        const nameSearch = nameSearchInput.value.trim();
        const citySearch = citySearchInput ? citySearchInput.value.trim() : '';
        const phoneSearch = phoneSearchInput ? phoneSearchInput.value.trim() : '';
        
        // Show/hide clear button
        if (clearBtn) {
            const hasAnyFilter = nameSearch || citySearch || phoneSearch;
            clearBtn.style.display = hasAnyFilter ? 'block' : 'none';
        }
        
        // Update current search terms
        currentSearchTerm = nameSearch;
        currentCitySearch = citySearch;
        currentPhoneSearch = phoneSearch;
        
        // Reset to first page when filtering
        currentPage = 0;
        
        // Perform search
        loadPersons(nameSearch, citySearch, phoneSearch);
    };
    
    // Handle name input typing with debounce (for suggestions)
    nameSearchInput.addEventListener('input', function() {
        const searchTerm = this.value.trim();
        
        // Clear previous timeout
        if (searchTimeout) {
            clearTimeout(searchTimeout);
        }
        
        if (searchTerm.length >= 1) {
            // Debounce: wait 300ms before showing suggestions
            searchTimeout = setTimeout(() => {
                searchPersonNames(searchTerm);
            }, 300);
        } else {
            // Clear suggestions
            if (suggestionsDiv) {
            suggestionsDiv.innerHTML = '';
            suggestionsDiv.style.display = 'none';
            }
        }
        
        // Perform filtered search with debounce
        if (searchTimeout) {
            clearTimeout(searchTimeout);
        }
        searchTimeout = setTimeout(performFilteredSearch, 500);
    });
    
    // Handle city input with debounce
    if (citySearchInput) {
        citySearchInput.addEventListener('input', function() {
            if (searchTimeout) {
                clearTimeout(searchTimeout);
            }
            searchTimeout = setTimeout(performFilteredSearch, 500);
        });
    }
    
    // Handle phone input with debounce
    if (phoneSearchInput) {
        phoneSearchInput.addEventListener('input', function() {
            if (searchTimeout) {
                clearTimeout(searchTimeout);
        }
            searchTimeout = setTimeout(performFilteredSearch, 500);
    });
    }
    
    // Handle clicking outside to close suggestions
    document.addEventListener('click', function(event) {
        if (suggestionsDiv && !nameSearchInput.contains(event.target) && !suggestionsDiv.contains(event.target)) {
            suggestionsDiv.style.display = 'none';
        }
    });
    
    // Handle Enter key on name search
    nameSearchInput.addEventListener('keydown', function(e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            performFilteredSearch();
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
    loadPersons(searchTerm, currentCitySearch, currentPhoneSearch);
}

// Clear search
function clearSearch() {
    const nameSearchInput = document.getElementById('personSearch');
    const citySearchInput = document.getElementById('citySearch');
    const phoneSearchInput = document.getElementById('phoneSearch');
    const suggestionsDiv = document.getElementById('searchSuggestions');
    const clearBtn = document.getElementById('clearSearch');
    
    if (nameSearchInput) {
        nameSearchInput.value = '';
    }
    if (citySearchInput) {
        citySearchInput.value = '';
    }
    if (phoneSearchInput) {
        phoneSearchInput.value = '';
    }
    if (suggestionsDiv) {
        suggestionsDiv.innerHTML = '';
        suggestionsDiv.style.display = 'none';
    }
    if (clearBtn) {
        clearBtn.style.display = 'none';
    }
    
    currentSearchTerm = '';
    currentCitySearch = '';
    currentPhoneSearch = '';
    currentPage = 0;
    loadPersons(); // Load all persons
}

// Initialize person search for add payment form
let paymentPersonSearchTimeout = null;
let allPersonsForPayment = [];

function initializePersonSearchForPayment() {
    const searchInput = document.getElementById('personNameSearch');
    const suggestionsDiv = document.getElementById('personSuggestions');
    
    if (!searchInput || !suggestionsDiv) return;
    
    // Load all persons initially
    loadAllPersonsForPayment();
    
    // Handle input typing with debounce
    searchInput.addEventListener('input', function() {
        const searchTerm = this.value.trim().toLowerCase();
        
        // Clear previous timeout
        if (paymentPersonSearchTimeout) {
            clearTimeout(paymentPersonSearchTimeout);
        }
        
        // Clear person ID when typing
        const personIdInput = document.getElementById('personId');
        if (personIdInput) {
            personIdInput.value = '';
        }
        
        // Show suggestions only if user is typing (length >= 1)
        if (searchTerm.length >= 1) {
            // Debounce: wait 300ms before searching
            paymentPersonSearchTimeout = setTimeout(() => {
                searchPersonsForPayment(searchTerm);
            }, 300);
        } else {
            suggestionsDiv.innerHTML = '';
            suggestionsDiv.style.display = 'none';
        }
    });
    
    // Handle clicking outside to close suggestions
    document.addEventListener('click', function(event) {
        if (!searchInput.contains(event.target) && !suggestionsDiv.contains(event.target)) {
            suggestionsDiv.style.display = 'none';
        }
    });
}

// Load all persons for payment form
async function loadAllPersonsForPayment() {
    try {
        const response = await fetch('/api/persons');
        if (!response.ok) {
            throw new Error('Failed to fetch persons');
        }
        allPersonsForPayment = await response.json();
    } catch (error) {
        console.error('Error loading persons for payment form:', error);
    }
}

// Search persons for payment form
function searchPersonsForPayment(searchTerm) {
    const suggestionsDiv = document.getElementById('personSuggestions');
    if (!suggestionsDiv) return;
    
    const searchTermLower = searchTerm.toLowerCase();
    const filteredPersons = allPersonsForPayment.filter(person => 
        person.name && person.name.toLowerCase().includes(searchTermLower)
    );
    
    if (filteredPersons && filteredPersons.length > 0) {
        suggestionsDiv.innerHTML = filteredPersons.map(person => {
            const personId = person.id || '';
            const personName = person.name || '';
            // Escape single quotes and double quotes properly
            const escapedName = personName.replace(/'/g, "\\'").replace(/"/g, '&quot;');
            return `<div class="suggestion-item" onclick="selectPersonForPayment('${personId}', '${escapedName}')">${highlightMatchForPayment(personName, searchTerm)}</div>`;
        }).join('');
        suggestionsDiv.style.display = 'block';
    } else {
        suggestionsDiv.innerHTML = '<div class="suggestion-item no-results">No matching persons found</div>';
        suggestionsDiv.style.display = 'block';
    }
}

// Highlight matching text in suggestions for payment form
function highlightMatchForPayment(text, searchTerm) {
    if (!searchTerm) return text;
    const regex = new RegExp(`(${searchTerm})`, 'gi');
    return text.replace(regex, '<strong>$1</strong>');
}

// Select a person from suggestions for payment form
function selectPersonForPayment(personId, personName) {
    const searchInput = document.getElementById('personNameSearch');
    const suggestionsDiv = document.getElementById('personSuggestions');
    const personIdInput = document.getElementById('personId');
    
    if (searchInput) {
        searchInput.value = personName;
    }
    if (personIdInput) {
        personIdInput.value = personId;
    }
    if (suggestionsDiv) {
        suggestionsDiv.style.display = 'none';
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

// Load cities for dropdown
async function loadCities() {
    const citySelect = document.getElementById('city');
    if (!citySelect) return;
    
    try {
        const response = await fetch('/api/cities');
        const cities = await response.json();
        
        citySelect.innerHTML = '<option value="">Select City</option>';
        if (cities && cities.length > 0) {
            cities.forEach(city => {
                const option = document.createElement('option');
                option.value = city;
                option.textContent = city;
                citySelect.appendChild(option);
            });
        }
    } catch (error) {
        console.error('Error loading cities:', error);
    }
}

// Show add city input
function showAddCityInput() {
    const citySelect = document.getElementById('city');
    const newCityInput = document.getElementById('newCityInput');
    const addCityBtn = document.getElementById('addCityBtn');
    const saveCityBtn = document.getElementById('saveCityBtn');
    const cancelCityBtn = document.getElementById('cancelCityBtn');
    
    if (citySelect && newCityInput && addCityBtn && saveCityBtn && cancelCityBtn) {
        citySelect.style.display = 'none';
        newCityInput.style.display = 'block';
        addCityBtn.style.display = 'none';
        saveCityBtn.style.display = 'inline-block';
        cancelCityBtn.style.display = 'inline-block';
        newCityInput.focus();
    }
}

// Cancel adding city
function cancelAddCity() {
    const citySelect = document.getElementById('city');
    const newCityInput = document.getElementById('newCityInput');
    const addCityBtn = document.getElementById('addCityBtn');
    const saveCityBtn = document.getElementById('saveCityBtn');
    const cancelCityBtn = document.getElementById('cancelCityBtn');
    
    if (citySelect && newCityInput && addCityBtn && saveCityBtn && cancelCityBtn) {
        citySelect.style.display = 'block';
        newCityInput.style.display = 'none';
        newCityInput.value = '';
        addCityBtn.style.display = 'inline-block';
        saveCityBtn.style.display = 'none';
        cancelCityBtn.style.display = 'none';
    }
}

// Save new city
async function saveNewCity() {
    const newCityInput = document.getElementById('newCityInput');
    const citySelect = document.getElementById('city');
    
    if (!newCityInput || !citySelect) return;
    
    const cityName = newCityInput.value.trim();
    
    if (!cityName) {
        showAlert('Please enter a city name', 'error');
        newCityInput.focus();
        return;
    }
    
    try {
        const formData = new FormData();
        formData.append('name', cityName);
        
        const response = await fetch('/api/cities', {
            method: 'POST',
            body: formData
        });
        
        const result = await response.json();
        
        if (response.ok && result.success) {
            // Add the new city to the dropdown
            const option = document.createElement('option');
            option.value = result.cityName;
            option.textContent = result.cityName;
            option.selected = true;
            citySelect.appendChild(option);
            
            // Reset the add city UI
            cancelAddCity();
            
            showAlert('City added successfully!', 'success');
        } else {
            showAlert(result.message || 'Error adding city. Please try again.', 'error');
            newCityInput.focus();
        }
    } catch (error) {
        console.error('Error saving city:', error);
        showAlert('Error adding city. Please try again.', 'error');
        newCityInput.focus();
    }
}

// Submit person form
async function submitPersonForm(event) {
    event.preventDefault();
    
    const formData = new FormData();
    formData.append('name', document.getElementById('name').value);
    formData.append('type', document.getElementById('type').value);
    formData.append('street', document.getElementById('street').value);
    formData.append('houseNumber', document.getElementById('houseNumber').value);
    formData.append('nearbyLocation', document.getElementById('nearbyLocation').value);
    formData.append('district', document.getElementById('district').value);
    const citySelect = document.getElementById('city');
    if (citySelect && citySelect.value) {
        formData.append('city', citySelect.value);
    }
    formData.append('state', document.getElementById('state').value);
    formData.append('pinCode', document.getElementById('pinCode').value);
    formData.append('country', document.getElementById('country').value);
    formData.append('phoneNumber', document.getElementById('phoneNumber').value);
    formData.append('alternativePhoneNumber', document.getElementById('alternativePhoneNumber').value);
    
    // Append photo if selected
    const photoInput = document.getElementById('photo');
    if (photoInput && photoInput.files && photoInput.files.length > 0) {
        formData.append('photo', photoInput.files[0]);
    }
    
    try {
        const response = await fetch('/api/persons', {
            method: 'POST',
            body: formData
        });
        
        if (response.ok) {
            showAlert('Person added successfully!', 'success');
            document.getElementById('personForm').reset();
            setTimeout(() => {
                window.location.href = '/persons';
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
        // SILVER - Commented out, only GOLD now
        if (itemType === 'GOLD') { // || itemType === 'SILVER') {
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

// Initialize Note 1 character counter
function initializeNote1Counter() {
    const note1Input = document.getElementById('note1');
    if (note1Input) {
        // Update character count on initial load
        validateNote1(note1Input);
        
        // Also update on input events (already handled by oninput in HTML, but ensure it's working)
        note1Input.addEventListener('input', function() {
            validateNote1(this);
        });
    }
}

// Format date from YYYY-MM-DD to DD-MM-YYYY
function formatDateToDDMMYYYY(dateInput) {
    if (dateInput.value) {
        const date = new Date(dateInput.value + 'T00:00:00');
        const day = String(date.getDate()).padStart(2, '0');
        const month = String(date.getMonth() + 1).padStart(2, '0');
        const year = date.getFullYear();
        const formattedDate = `${day}-${month}-${year}`;
        
        // Store the formatted date in a hidden field or data attribute
        dateInput.setAttribute('data-formatted-date', formattedDate);
    }
}

// Initialize Date Picker with DD-MM-YYYY format
function initializeDatePicker() {
    const dateInput = document.getElementById('paymentDate');
    if (!dateInput) return;
    
    // When date is selected, format it
    dateInput.addEventListener('change', function() {
        formatDateToDDMMYYYY(this);
    });
}

// Validate date input format DD-MM-YYYY
function validateDateInput(input) {
    const value = input.value.trim();
    
    if (value === '') {
        input.setCustomValidity('');
        return true;
    }
    
    // Check format DD-MM-YYYY
    const datePattern = /^(\d{2})-(\d{2})-(\d{4})$/;
    if (!datePattern.test(value)) {
        input.setCustomValidity('Please enter date in DD-MM-YYYY format (e.g., 25-12-2024)');
        return false;
    }
    
    const parts = value.split('-');
    const day = parseInt(parts[0], 10);
    const month = parseInt(parts[1], 10);
    const year = parseInt(parts[2], 10);
    
    // Validate date
    if (month < 1 || month > 12) {
        input.setCustomValidity('Invalid month. Month must be between 01 and 12.');
        return false;
    }
    
    if (day < 1 || day > 31) {
        input.setCustomValidity('Invalid day. Day must be between 01 and 31.');
        return false;
    }
    
    // Check if date is valid
    const date = new Date(year, month - 1, day);
    if (date.getDate() !== day || date.getMonth() !== month - 1 || date.getFullYear() !== year) {
        input.setCustomValidity('Invalid date. Please check the day, month, and year.');
        return false;
    }
    
    input.setCustomValidity('');
    return true;
}

// Validate Receipt Number format
function validateReceiptNumber(input) {
    let value = input.value.toUpperCase();
    input.value = value; // Force uppercase
    
    // Remove any non-alphanumeric characters
    value = value.replace(/[^A-Z0-9]/g, '');
    input.value = value;
    
    // Check if empty (optional field)
    if (value === '') {
        input.setCustomValidity('');
        return true;
    }
    
    // Check total length (1-10 characters)
    if (value.length < 1 || value.length > 10) {
        input.setCustomValidity('Receipt number must be 1 to 10 characters long.');
        return false;
    }
    
    // Validate format: 1-3 letters followed by 1-4 numbers
    const pattern = /^[A-Z]{1,3}[0-9]{1,4}$/;
    
    if (!pattern.test(value)) {
        input.setCustomValidity('Format: 1-3 uppercase letters followed by 1-4 numbers (e.g., ABC1234, A1234, BB23, CCC1)');
        return false;
    }
    
    input.setCustomValidity('');
    return true;
}

// Validate Note 1 format (allows special characters, max 15 characters) and convert alphabetic characters to uppercase
function validateNote1(textarea) {
    let value = textarea.value;
    
    // Convert only alphabetic characters to uppercase, preserve all other characters (special characters, numbers, spaces)
    value = value.replace(/[a-z]/g, function(match) {
        return match.toUpperCase();
    });
    textarea.value = value;
    
    // Update character count
    const charCount = value.length;
    const charCountElement = document.getElementById('note1CharCount');
    if (charCountElement) {
        charCountElement.textContent = charCount;
    }
    
    // Check if empty (optional field)
    if (value === '') {
        textarea.setCustomValidity('');
        return true;
    }
    
    // Check length (max 15 characters)
    if (charCount > 15) {
        // Truncate to 15 characters
        textarea.value = value.substring(0, 15);
        if (charCountElement) {
            charCountElement.textContent = '15';
        }
        textarea.setCustomValidity('Note 1 must not exceed 15 characters.');
        return false;
    }
    
    textarea.setCustomValidity('');
    return true;
}

// Convert Note 2 alphabetic characters to uppercase
function convertNote2ToUppercase(textarea) {
    let value = textarea.value;
    // Convert only alphabetic characters to uppercase, preserve other characters
    value = value.replace(/[a-z]/g, function(match) {
        return match.toUpperCase();
    });
    textarea.value = value;
}

// Submit payment form
async function submitPaymentForm(event) {
    event.preventDefault();
    
    // Validate person is selected
    const personIdInput = document.getElementById('personId');
    if (!personIdInput || !personIdInput.value || personIdInput.value.trim() === '') {
        showAlert('Please select a person', 'error');
        const personNameSearch = document.getElementById('personNameSearch');
        if (personNameSearch) personNameSearch.focus();
        return false;
    }
    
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
    // SILVER - Commented out, only GOLD now
    if (itemTypeValue === 'GOLD') { // || itemTypeValue === 'SILVER') {
        const gramsInput = document.getElementById('grams');
        if (!gramsInput || !gramsInput.value || parseFloat(gramsInput.value) <= 0) {
            showAlert('Please enter grams for ' + itemTypeValue, 'error');
            if (gramsInput) gramsInput.focus();
            return false;
        }
    }
    
    // Validate receipt number if provided
    const receiptNumberInput = document.getElementById('receiptNumber');
    if (receiptNumberInput && receiptNumberInput.value.trim() !== '') {
        if (!validateReceiptNumber(receiptNumberInput)) {
            showAlert(receiptNumberInput.validationMessage || 'Invalid Receipt # format. Format: 1-3 uppercase letters followed by 1-4 numbers (e.g., ABC1234, A1234, BB23, CCC1)', 'error');
            receiptNumberInput.focus();
            return false;
        }
    }
    
    // Get payment date - use formatted date if available, otherwise use the date input value
    const paymentDateInput = document.getElementById('paymentDate');
    let paymentDateValue = null;
    if (paymentDateInput && paymentDateInput.value) {
        // Get the formatted date from data attribute or format it
        const formattedDate = paymentDateInput.getAttribute('data-formatted-date');
        if (formattedDate) {
            paymentDateValue = formattedDate;
        } else {
            // Format the date value
            const date = new Date(paymentDateInput.value + 'T00:00:00');
            const day = String(date.getDate()).padStart(2, '0');
            const month = String(date.getMonth() + 1).padStart(2, '0');
            const year = date.getFullYear();
            paymentDateValue = `${day}-${month}-${year}`;
        }
    }
    
    // Validate Note 1 if provided
    const note1Input = document.getElementById('note1');
    if (note1Input && note1Input.value.trim() !== '') {
        if (!validateNote1(note1Input)) {
            showAlert(note1Input.validationMessage || 'Note 1 must be maximum 15 characters.', 'error');
            note1Input.focus();
            return false;
        }
    }
    
    const formData = new FormData();
    formData.append('personId', document.getElementById('personId').value);
    formData.append('type', document.getElementById('paymentType').value);
    formData.append('amount', document.getElementById('amount').value);
    
    // Append receipt number if provided
    if (receiptNumberInput && receiptNumberInput.value.trim() !== '') {
        formData.append('receiptNumber', receiptNumberInput.value.trim().toUpperCase());
    }
    
    // Append payment date if provided
    if (paymentDateValue) {
        formData.append('paymentDate', paymentDateValue);
    }
    
    // Append Note 1 if provided
    if (note1Input && note1Input.value.trim() !== '') {
        formData.append('note1', note1Input.value.trim());
    }
    
    // Append Note 2 if provided
    const note2Input = document.getElementById('note2');
    if (note2Input && note2Input.value.trim() !== '') {
        formData.append('note2', note2Input.value.trim());
    }
    
    // Append status if provided
    const statusInput = document.getElementById('status');
    if (statusInput && statusInput.value.trim() !== '') {
        formData.append('status', statusInput.value.trim());
    }
    
    // Always append itemType (required field, validated above to ensure it's not empty)
    formData.append('itemType', itemTypeValue);
    console.log('=== Frontend Debug ===');
    console.log('✓ Item Type selected: "' + itemTypeValue + '"');
    console.log('✓ FormData itemType appended: "' + itemTypeValue + '"');
    
    // Append grams if GOLD or SILVER is selected
    // SILVER - Commented out, only GOLD now
    if (itemTypeValue === 'GOLD') { // || itemTypeValue === 'SILVER') {
        const gramsInput = document.getElementById('grams');
        if (gramsInput && gramsInput.value) {
            formData.append('grams', gramsInput.value);
            console.log('✓ Grams appended: "' + gramsInput.value + '"');
        }
    }
    
    // Handle multiple receipt files (if files are selected, must be 2-5; all files are optional)
    const receiptFilesInput = document.getElementById('receiptFiles');
    const fileCount = selectedReceiptFiles.length;
    
    if (fileCount > 0) {
        // Validate file count: if files are selected, must be between 2 and 5
        // if (fileCount < 2) {
        //     showAlert('If uploading receipt files, please select at least 2 files (or leave empty - all files are optional).', 'error');
        //     if (receiptFilesInput) receiptFilesInput.focus();
        //     return false;
        // }
        
        if (fileCount > 5) {
            showAlert('Maximum 5 receipt files allowed. Please select 2 to 5 files, or leave empty.', 'error');
            if (receiptFilesInput) receiptFilesInput.focus();
            return false;
        }
        
        // Append all receipt files from the global array
        selectedReceiptFiles.forEach(file => {
            formData.append('receiptFiles', file);
        });
        console.log('Receipt files appended: ' + fileCount);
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

// Store selected files globally to manage removal
let selectedReceiptFiles = [];

// Update file list display for receipt files
function updateFileList() {
    const receiptFilesInput = document.getElementById('receiptFiles');
    const fileListDiv = document.getElementById('fileList');
    
    if (!receiptFilesInput || !fileListDiv) return;
    
    // Get newly selected files
    const newFiles = Array.from(receiptFilesInput.files);
    
    if (newFiles.length === 0) {
        // If no new files, just refresh the display with existing files
        renderFileList();
        return;
    }
    
    // Check total count after adding new files
    const totalCount = selectedReceiptFiles.length + newFiles.length;
    
    if (totalCount > 5) {
        showAlert('Maximum 5 files allowed. Please remove some files first.', 'error');
        // Clear the input
        receiptFilesInput.value = '';
        renderFileList();
        return;
    }
    
    // Add new files to existing list (avoid duplicates by checking name and size)
    newFiles.forEach(newFile => {
        const isDuplicate = selectedReceiptFiles.some(existingFile => 
            existingFile.name === newFile.name && existingFile.size === newFile.size
        );
        if (!isDuplicate) {
            selectedReceiptFiles.push(newFile);
        }
    });
    
    // Update the file input to reflect all selected files
    const dataTransfer = new DataTransfer();
    selectedReceiptFiles.forEach(file => {
        dataTransfer.items.add(file);
    });
    receiptFilesInput.files = dataTransfer.files;
    
    // Clear the input field display (but keep files in our array)
    receiptFilesInput.value = '';
    
    // Render the updated file list
    renderFileList();
}

// Render the file list display
function renderFileList() {
    const fileListDiv = document.getElementById('fileList');
    if (!fileListDiv) return;
    
    if (selectedReceiptFiles.length === 0) {
        fileListDiv.innerHTML = '';
        return;
    }
    
    // Show warning if needed
    let warningMessage = '';
    if (selectedReceiptFiles.length > 5) {
        warningMessage = '<div style="color: #e74c3c; margin-bottom: 10px; padding: 8px; background: #ffe6e6; border-radius: 4px;">⚠ Maximum 5 files allowed. Please remove extra files.</div>';
    }
    // else if (selectedReceiptFiles.length > 0 && selectedReceiptFiles.length < 2) {
    //     warningMessage = '<div style="color: #f39c12; margin-bottom: 10px; padding: 8px; background: #fff3cd; border-radius: 4px;">ℹ If uploading files, please select at least 2 files (or leave empty - all files are optional).</div>';
    // }
    
    // Display files with remove buttons
    const fileList = selectedReceiptFiles.map((file, index) => {
        // Escape file name to prevent XSS
        const fileName = file.name.replace(/</g, '&lt;').replace(/>/g, '&gt;');
        return `<div id="file-item-${index}" style="margin: 8px 0; padding: 10px; background: #f8f9fa; border: 1px solid #dee2e6; border-radius: 4px; display: flex; justify-content: space-between; align-items: center;">
            <span style="flex: 1; color: #333; font-weight: 500;">${fileName}</span>
            <span style="color: #666; margin: 0 10px; font-size: 12px;">(${(file.size / 1024).toFixed(2)} KB)</span>
            <button type="button" onclick="removeFile(${index})" style="background: #e74c3c; color: white; border: none; padding: 6px 15px; border-radius: 4px; cursor: pointer; font-size: 12px; font-weight: 500;">Remove</button>
        </div>`;
    }).join('');
    
    fileListDiv.innerHTML = warningMessage + fileList;
}

// Remove file from the list
function removeFile(index) {
    if (index < 0 || index >= selectedReceiptFiles.length) return;
    
    // Remove file from array
    selectedReceiptFiles.splice(index, 1);
    
    // Update the file input to reflect remaining files
    const receiptFilesInput = document.getElementById('receiptFiles');
    if (receiptFilesInput) {
        const dataTransfer = new DataTransfer();
        selectedReceiptFiles.forEach(file => {
            dataTransfer.items.add(file);
        });
        receiptFilesInput.files = dataTransfer.files;
        // Clear the input display
        receiptFilesInput.value = '';
    }
    
    // Re-render the file list
    renderFileList();
}

// Preview photo when file is selected
function previewPhoto(event) {
    const file = event.target.files[0];
    const photoPreview = document.getElementById('photoPreview');
    const photoPlaceholder = document.getElementById('photoPlaceholder');
    
    if (file) {
        const reader = new FileReader();
        
        reader.onload = function(e) {
            if (photoPreview) {
                photoPreview.src = e.target.result;
                photoPreview.style.display = 'block';
            }
            if (photoPlaceholder) {
                photoPlaceholder.style.display = 'none';
            }
        };
        
        reader.readAsDataURL(file);
    } else {
        if (photoPreview) {
            photoPreview.style.display = 'none';
            photoPreview.src = '';
        }
        if (photoPlaceholder) {
            photoPlaceholder.style.display = 'block';
        }
    }
}

// Convert Name field to uppercase (alphabetic characters only)
function convertNameToUppercase(input) {
    let value = input.value;
    // Remove any non-alphabetic characters (keep only A-Z, a-z, and spaces)
    value = value.replace(/[^A-Za-z\s]/g, '');
    // Convert all alphabetic characters to uppercase
    value = value.toUpperCase();
    input.value = value;
}

// Convert alphanumeric fields to uppercase (City, Street, House Number, Near by Location)
function convertAlphanumericToUppercase(input) {
    let value = input.value;
    // Convert only alphabetic characters to uppercase, preserve numbers and other characters
    value = value.replace(/[a-z]/g, function(match) {
        return match.toUpperCase();
    });
    input.value = value;
}

