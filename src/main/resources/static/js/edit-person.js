// Initialize on page load
document.addEventListener('DOMContentLoaded', function() {
    initializeSidebar();
    loadStates();
    loadCities();
    loadPersonData();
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
        
        updateToggleIcon();
    }
}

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
    
    setTimeout(() => {
        alertContainer.innerHTML = '';
    }, 5000);
}

// Load person data
async function loadPersonData() {
    const pathParts = window.location.pathname.split('/');
    const personId = pathParts[pathParts.length - 1];
    
    try {
        const response = await fetch(`/api/persons/${personId}`);
        if (!response.ok) {
            throw new Error('Failed to load person data');
        }
        
        const person = await response.json();
        
        // Populate form
        document.getElementById('personId').value = person.id;
        const nameInput = document.getElementById('name');
        nameInput.value = person.name || '';
        if (nameInput.value) convertNameToUppercase(nameInput);
        
        document.getElementById('type').value = person.type || '';
        document.getElementById('phoneNumber').value = person.phoneNumber || '';
        document.getElementById('alternativePhoneNumber').value = person.alternativePhoneNumber || '';
        
        const houseNumberInput = document.getElementById('houseNumber');
        houseNumberInput.value = person.houseNumber || '';
        if (houseNumberInput.value) convertAlphanumericToUppercase(houseNumberInput);
        
        const streetInput = document.getElementById('street');
        streetInput.value = person.street || '';
        if (streetInput.value) convertAlphanumericToUppercase(streetInput);
        
        const nearbyLocationInput = document.getElementById('nearbyLocation');
        nearbyLocationInput.value = person.nearbyLocation || '';
        if (nearbyLocationInput.value) convertAlphanumericToUppercase(nearbyLocationInput);
        
        document.getElementById('state').value = person.state || '';
        document.getElementById('district').value = person.district || '';
        document.getElementById('pinCode').value = person.pinCode || '';
        document.getElementById('country').value = person.country || 'India';
        
        // Load districts for the selected state
        if (person.state) {
            const savedDistrict = person.district || '';
            await loadDistrictsByState(person.state);
            // Set district after districts are loaded
            setTimeout(() => {
                const districtSelect = document.getElementById('district');
                if (districtSelect && savedDistrict) {
                    districtSelect.value = savedDistrict;
                }
            }, 500);
        }
        
        // Set city after cities are loaded
        if (person.city) {
            setTimeout(() => {
                const citySelect = document.getElementById('city');
                if (citySelect && person.city) {
                    citySelect.value = person.city;
                }
            }, 500);
        }
        
        // Show current photo in preview box if exists
        if (person.photoName) {
            const currentPhotoPreview = document.getElementById('currentPhotoPreview');
            const photoPlaceholder = document.getElementById('photoPlaceholder');
            const photoPreview = document.getElementById('photoPreview');
            
            if (currentPhotoPreview) {
                currentPhotoPreview.src = `/api/persons/${personId}/photo`;
                currentPhotoPreview.style.display = 'block';
            }
            if (photoPlaceholder) {
                photoPlaceholder.style.display = 'none';
            }
            if (photoPreview) {
                photoPreview.style.display = 'none';
            }
        }
    } catch (error) {
        console.error('Error loading person data:', error);
        showAlert('Error loading person data. Please try again.', 'error');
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
            districtSelect.innerHTML = '<option value="">Select City/District</option>';
        }
        return;
    }
    
    try {
        const response = await fetch(`/api/persons/metadata/districts?state=${encodeURIComponent(state)}`);
        const districts = await response.json();
        
        districtSelect.innerHTML = '<option value="">Select City/District</option>';
        districts.forEach(district => {
            const option = document.createElement('option');
            option.value = district;
            option.textContent = district;
            districtSelect.appendChild(option);
        });
        
        // Set the selected district if it was already set
        const currentDistrict = document.getElementById('district').getAttribute('data-current-value');
        if (currentDistrict) {
            districtSelect.value = currentDistrict;
        }
    } catch (error) {
        console.error('Error loading districts:', error);
        if (districtSelect) {
            districtSelect.innerHTML = '<option value="">Select City/District</option>';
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

// Preview photo when file is selected (override for edit page to hide current photo)
function previewPhoto(event) {
    const file = event.target.files[0];
    const photoPreview = document.getElementById('photoPreview');
    const currentPhotoPreview = document.getElementById('currentPhotoPreview');
    const photoPlaceholder = document.getElementById('photoPlaceholder');
    
    if (file) {
        const reader = new FileReader();
        
        reader.onload = function(e) {
            if (photoPreview) {
                photoPreview.src = e.target.result;
                photoPreview.style.display = 'block';
            }
            if (currentPhotoPreview) {
                currentPhotoPreview.style.display = 'none';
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
        // Show current photo again if no new file selected
        if (currentPhotoPreview && currentPhotoPreview.src) {
            currentPhotoPreview.style.display = 'block';
        } else if (photoPlaceholder) {
            photoPlaceholder.style.display = 'block';
        }
    }
}

// Submit person form
async function submitPersonForm(event) {
    event.preventDefault();
    
    const personId = document.getElementById('personId').value;
    if (!personId) {
        showAlert('Person ID is missing. Please go back and try again.', 'error');
        return;
    }
    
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
        const response = await fetch(`/api/persons/${personId}`, {
            method: 'PUT',
            body: formData
        });
        
        if (response.ok) {
            showAlert('Person updated successfully!', 'success');
            setTimeout(() => {
                window.location.href = '/persons';
            }, 1500);
        } else {
            showAlert('Error updating person. Please try again.', 'error');
        }
    } catch (error) {
        console.error('Error submitting form:', error);
        showAlert('Error updating person. Please try again.', 'error');
    }
}

