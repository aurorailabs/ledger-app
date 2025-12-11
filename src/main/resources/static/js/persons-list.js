// Global variables for persons list page
let personsListCurrentPage = 0;
let personsListPageSize = 10;
let personsListTotalPages = 0;
let personsListTotalElements = 0;
let personsListSearchTimeout = null;
let personsListCurrentSearchTerm = '';

// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    // Only initialize if we're on the persons list page
    if (window.location.pathname === '/persons') {
        loadPersonsList();
        initializePersonsSearch();
    }
});

// Show alert message (use app.js function if available, otherwise define)
function showPersonsAlert(message, type = 'success') {
    if (typeof showAlert === 'function') {
        showAlert(message, type);
    } else {
        const alertContainer = document.getElementById('alertContainer');
        if (!alertContainer) return;
        
        const alertClass = type === 'success' ? 'alert-success' : 'alert-error';
        alertContainer.innerHTML = `<div class="alert ${alertClass}">${message}</div>`;
        
        setTimeout(() => {
            alertContainer.innerHTML = '';
        }, 5000);
    }
}

// Load persons list
async function loadPersonsList(searchTerm = '') {
    console.log('loadPersons called with searchTerm:', searchTerm);
    const loading = document.getElementById('loading');
    const table = document.getElementById('personsTable');
    const tableBody = document.getElementById('personsTableBody');
    const paginationContainer = document.getElementById('paginationContainer');
    
    if (!loading || !table || !tableBody) {
        console.error('Required DOM elements not found');
        return;
    }
    
    loading.style.display = 'block';
    table.style.display = 'none';
    if (paginationContainer) paginationContainer.style.display = 'none';
    
    try {
        let url;
        if (searchTerm && searchTerm.trim() !== '') {
            url = `/api/persons/search/summaries?q=${encodeURIComponent(searchTerm)}&page=${personsListCurrentPage}&size=${personsListPageSize}`;
        } else {
            url = `/api/persons/summaries?page=${personsListCurrentPage}&size=${personsListPageSize}`;
        }
        
        console.log('Fetching URL:', url);
        const response = await fetch(url);
        console.log('Response status:', response.status, response.statusText);
        
        if (!response.ok) {
            const errorText = await response.text();
            console.error('Error response:', errorText);
            throw new Error(`HTTP error! status: ${response.status}`);
        }
        
        const data = await response.json();
        console.log('Persons data received:', data);
        
        loading.style.display = 'none';
        
        // Handle both Page object (with content) and direct array
        const persons = data.content || data;
        const personsList = Array.isArray(persons) ? persons : [];
        
        console.log('Persons list to render:', personsList);
        if (personsList.length > 0) {
            console.log('First person object:', JSON.stringify(personsList[0], null, 2));
            console.log('First person city:', personsList[0].city);
            console.log('First person street:', personsList[0].street);
            console.log('All person fields:', Object.keys(personsList[0]));
        }
        
        if (personsList.length > 0) {
            table.style.display = 'table';
            if (paginationContainer) paginationContainer.style.display = 'flex';
            
            personsListTotalPages = data.totalPages || 1;
            personsListTotalElements = data.totalElements || personsList.length;
            
            renderPersonsTable(personsList);
            updatePersonsPaginationInfo();
        } else {
            const message = searchTerm ? `No persons found matching "${searchTerm}"` : 'No persons found. Add a person to get started.';
            tableBody.innerHTML = `<tr><td colspan="5" style="text-align: center; padding: 40px;">${message}</td></tr>`;
            table.style.display = 'table';
        }
    } catch (error) {
        console.error('Error loading persons:', error);
        if (loading) loading.style.display = 'none';
        showPersonsAlert('Error loading persons. Please try again.', 'error');
        
        // Show error message in table
        if (tableBody) {
            tableBody.innerHTML = `<tr><td colspan="5" style="text-align: center; padding: 40px; color: red;">Error loading persons. Please refresh the page.</td></tr>`;
            if (table) table.style.display = 'table';
        }
    }
}

// Render persons table
function renderPersonsTable(persons) {
    const tableBody = document.getElementById('personsTableBody');
    if (!tableBody) return;
    
    tableBody.innerHTML = persons.map(person => {
        const personName = person.personName || 'N/A';
        const personType = person.personType ? person.personType.toString() : 'N/A';
        // Explicitly get city field - ensure we're not accidentally using street
        // Debug: log what we're getting
        if (person.city !== undefined && person.city !== person.street) {
            console.log('Person', person.personName, '- City:', person.city, 'Street:', person.street);
        }
        const city = (person.city !== undefined && person.city !== null) ? person.city : 'N/A';
        const phoneNumber = person.phoneNumber || 'N/A';
        
        const hasPayments = person.hasPayments === true;
        const deleteButtonDisabled = hasPayments ? 'disabled' : '';
        const deleteButtonStyle = hasPayments 
            ? 'background: #95a5a6; color: white; border: none; padding: 5px 10px; border-radius: 4px; cursor: not-allowed; opacity: 0.6;' 
            : 'background: #e74c3c; color: white; border: none; padding: 5px 10px; border-radius: 4px; cursor: pointer;';
        const deleteButtonTitle = hasPayments 
            ? 'Cannot delete person with associated payments' 
            : 'Delete';
        const deleteButtonOnClick = hasPayments 
            ? '' 
            : `onclick="deletePerson(${person.personId}, '${personName.replace(/'/g, "\\'")}')"`;
        
        return `
            <tr>
                <td>${personName}</td>
                <td>${personType}</td>
                <td>${city}</td>
                <td>${phoneNumber}</td>
                <td>
                    <button class="btn-edit" onclick="editPerson(${person.personId})" title="Edit" style="background: #3498db; color: white; border: none; padding: 5px 10px; border-radius: 4px; cursor: pointer; margin-right: 5px;">Edit</button>
                    <button class="btn-delete" ${deleteButtonOnClick} title="${deleteButtonTitle}" style="${deleteButtonStyle}" ${deleteButtonDisabled}>Delete</button>
                </td>
            </tr>
        `;
    }).join('');
}

// Initialize search functionality
function initializePersonsSearch() {
    const searchInput = document.getElementById('personSearch');
    const clearBtn = document.getElementById('clearSearch');
    
    if (!searchInput) return;
    
    searchInput.addEventListener('input', function() {
        const searchTerm = this.value.trim();
        
        if (personsListSearchTimeout) {
            clearTimeout(personsListSearchTimeout);
        }
        
        if (clearBtn) {
            clearBtn.style.display = searchTerm ? 'block' : 'none';
        }
        
        if (searchTerm.length >= 1) {
            personsListSearchTimeout = setTimeout(() => {
                personsListCurrentSearchTerm = searchTerm;
                personsListCurrentPage = 0;
                loadPersonsList(searchTerm);
            }, 300);
        } else {
            personsListCurrentSearchTerm = '';
            personsListCurrentPage = 0;
            loadPersonsList();
        }
    });
}

// Clear search
function clearSearch() {
    const searchInput = document.getElementById('personSearch');
    const clearBtn = document.getElementById('clearSearch');
    
    if (searchInput) {
        searchInput.value = '';
    }
    if (clearBtn) {
        clearBtn.style.display = 'none';
    }
    
    personsListCurrentSearchTerm = '';
    personsListCurrentPage = 0;
    loadPersonsList();
}

// Pagination functions
function loadPreviousPage() {
    if (personsListCurrentPage > 0) {
        personsListCurrentPage--;
        loadPersonsList(personsListCurrentSearchTerm);
    }
}

function loadNextPage() {
    if (personsListCurrentPage < personsListTotalPages - 1) {
        personsListCurrentPage++;
        loadPersonsList(personsListCurrentSearchTerm);
    }
}

function updatePersonsPaginationInfo() {
    const pageInfo = document.getElementById('pageInfo');
    const paginationInfo = document.getElementById('paginationInfo');
    const prevBtn = document.getElementById('prevBtn');
    const nextBtn = document.getElementById('nextBtn');
    const pageSizeSelect = document.getElementById('pageSizeSelect');
    
    if (pageInfo) {
        pageInfo.textContent = `Page ${personsListCurrentPage + 1} of ${personsListTotalPages}`;
    }
    
    if (paginationInfo) {
        const start = personsListCurrentPage * personsListPageSize + 1;
        const end = Math.min((personsListCurrentPage + 1) * personsListPageSize, personsListTotalElements);
        paginationInfo.textContent = `Showing ${start} to ${end} of ${personsListTotalElements} entries`;
    }
    
    if (prevBtn) {
        prevBtn.disabled = personsListCurrentPage === 0;
    }
    
    if (nextBtn) {
        nextBtn.disabled = personsListCurrentPage >= personsListTotalPages - 1;
    }
    
    if (pageSizeSelect) {
        pageSizeSelect.value = personsListPageSize;
        // Remove existing listeners and add new one
        const newSelect = pageSizeSelect.cloneNode(true);
        pageSizeSelect.parentNode.replaceChild(newSelect, pageSizeSelect);
        newSelect.addEventListener('change', function(e) {
            personsListPageSize = parseInt(e.target.value);
            personsListCurrentPage = 0;
            loadPersonsList(personsListCurrentSearchTerm);
        });
    }
}

// Edit person
function editPerson(personId) {
    window.location.href = `/edit-person/${personId}`;
}

// Delete person
async function deletePerson(personId, personName) {
    if (!confirm(`Are you sure you want to delete ${personName}?`)) {
        return;
    }
    
    try {
        const response = await fetch(`/api/persons/${personId}`, {
            method: 'DELETE'
        });
        
        if (response.ok) {
            showPersonsAlert('Person deleted successfully!', 'success');
            loadPersonsList(personsListCurrentSearchTerm);
        } else {
            // Try to get error message from response
            const errorText = await response.text();
            const errorMessage = errorText || 'Error deleting person. Please try again.';
            showPersonsAlert(errorMessage, 'error');
        }
    } catch (error) {
        console.error('Error deleting person:', error);
        showPersonsAlert('Error deleting person. Please try again.', 'error');
    }
}

