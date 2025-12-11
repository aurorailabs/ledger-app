// Initialize on page load
// Note: selectedReceiptFiles is declared globally in app.js, so we use that one
// Track existing receipt files and files to delete
let existingReceiptFiles = [];
let receiptFileIdsToDelete = [];

document.addEventListener('DOMContentLoaded', async function() {
    console.log('Edit payment page loaded');
    initializeSidebar();
    
    // Wait a bit to ensure DOM is fully ready
    setTimeout(async () => {
        await loadPersonsForDropdown();
        initializeItemTypeHandler();
        initializeNote1Counter();
        initializeDatePicker();
        await loadPaymentData();
    }, 100);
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

// Load payment data for editing
async function loadPaymentData() {
    const pathParts = window.location.pathname.split('/').filter(part => part !== '');
    const paymentId = pathParts[pathParts.length - 1];
    
    console.log('URL pathname:', window.location.pathname);
    console.log('Path parts:', pathParts);
    console.log('Extracted payment ID:', paymentId);
    
    if (!paymentId || isNaN(paymentId)) {
        showAlert('Invalid payment ID. Please check the URL.', 'error');
        return;
    }
    
    try {
        console.log('Fetching payment data for ID:', paymentId);
        const response = await fetch(`/api/payments/${paymentId}`);
        console.log('Response status:', response.status, response.statusText);
        
        if (!response.ok) {
            const errorText = await response.text();
            console.error('Error response:', errorText);
            throw new Error(`Failed to load payment data: ${response.status} ${response.statusText}`);
        }
        
        const payment = await response.json();
        console.log('Payment data received:', JSON.stringify(payment, null, 2));
        
        // Verify payment data structure
        if (!payment || !payment.id) {
            console.error('Invalid payment data received:', payment);
            showAlert('Invalid payment data received. Please try again.', 'error');
            return;
        }
        
        // Wait a bit more to ensure all form elements are ready
        setTimeout(() => {
            console.log('Starting form population after delay...');
            populateForm(payment);
        }, 300);
    } catch (error) {
        console.error('Error loading payment data:', error);
        showAlert('Error loading payment data: ' + error.message, 'error');
    }
}

// Populate form with payment data
function populateForm(payment) {
    console.log('=== Starting form population ===');
    console.log('Payment object:', JSON.stringify(payment, null, 2));
    
    // Check if form exists
    const form = document.getElementById('paymentForm');
    if (!form) {
        console.error('Payment form not found!');
        showAlert('Form not found. Please refresh the page.', 'error');
        return;
    }
    
    // Verify all required form elements exist
    const requiredFields = ['paymentId', 'personId', 'paymentType', 'amount', 'itemType', 'receiptNumber', 'status', 'paymentDate', 'note1', 'note2', 'grams'];
    const missingFields = requiredFields.filter(fieldId => !document.getElementById(fieldId));
    if (missingFields.length > 0) {
        console.error('Missing form fields:', missingFields);
        showAlert('Some form fields are missing. Please refresh the page.', 'error');
        return;
    }
    console.log('✓ All form fields found');
    
    // Set payment ID
    const paymentIdInput = document.getElementById('paymentId');
    if (paymentIdInput) {
        paymentIdInput.value = payment.id || '';
        console.log('✓ Set payment ID:', payment.id);
    } else {
        console.error('Payment ID input not found!');
    }
    
    // Set person - ensure dropdown is ready
    const personSelect = document.getElementById('personId');
    if (!personSelect) {
        console.error('Person select not found!');
    } else if (payment.personId) {
        const setPersonValue = () => {
            const personIdStr = String(payment.personId);
            console.log('Looking for person ID:', personIdStr);
            console.log('Available options:', Array.from(personSelect.options).map(opt => opt.value + ' - ' + opt.text));
            
            // Check if the option exists
            const optionExists = Array.from(personSelect.options).some(opt => opt.value === personIdStr);
            if (optionExists) {
                personSelect.value = personIdStr;
                console.log('✓ Set person ID:', payment.personId, 'Name:', personSelect.options[personSelect.selectedIndex]?.text);
            } else {
                // If option doesn't exist yet, wait and retry (max 5 times)
                const retryCount = setPersonValue.retryCount || 0;
                if (retryCount < 5) {
                    setPersonValue.retryCount = retryCount + 1;
                    console.log(`Person option not found, retrying... (${retryCount + 1}/5)`);
                    setTimeout(setPersonValue, 300);
                } else {
                    console.error('Failed to set person ID after 5 retries');
                }
            }
        };
        setPersonValue();
    } else {
        console.warn('No personId in payment data');
    }
    
    // Set payment type
    const typeSelect = document.getElementById('paymentType');
    if (!typeSelect) {
        console.error('Payment type select not found!');
    } else {
        if (payment.type) {
            typeSelect.value = payment.type;
            console.log('✓ Set payment type:', payment.type);
        } else {
            typeSelect.value = '';
            console.warn('No payment type in data');
        }
    }
    
    // Set receipt number
    const receiptNumberInput = document.getElementById('receiptNumber');
    if (!receiptNumberInput) {
        console.error('Receipt number input not found!');
    } else {
        receiptNumberInput.value = payment.receiptNumber || '';
        console.log('✓ Set receipt number:', payment.receiptNumber || '(empty)');
    }
    
    // Set status
    const statusSelect = document.getElementById('status');
    if (!statusSelect) {
        console.error('Status select not found!');
    } else {
        if (payment.status) {
            statusSelect.value = payment.status;
            console.log('✓ Set status:', payment.status);
        } else {
            statusSelect.value = 'OPEN'; // Default
            console.log('✓ Set status to default: OPEN');
        }
    }
    
    // Set amount
    const amountInput = document.getElementById('amount');
    if (!amountInput) {
        console.error('Amount input not found!');
    } else {
        if (payment.amount != null) {
            amountInput.value = payment.amount;
            console.log('✓ Set amount:', payment.amount);
        } else {
            amountInput.value = '';
            console.warn('No amount in data');
        }
    }
    
    // Set item type
    const itemTypeSelect = document.getElementById('itemType');
    if (!itemTypeSelect) {
        console.error('Item type select not found!');
    } else {
        if (payment.itemType) {
            itemTypeSelect.value = payment.itemType;
            console.log('✓ Set item type:', payment.itemType);
            toggleGramsField();
        } else {
            itemTypeSelect.value = '';
            console.warn('No item type in data');
        }
    }
    
    // Set grams
    const gramsInput = document.getElementById('grams');
    if (!gramsInput) {
        console.error('Grams input not found!');
    } else {
        if (payment.grams != null && payment.grams > 0) {
            gramsInput.value = payment.grams;
            console.log('✓ Set grams:', payment.grams);
        } else {
            gramsInput.value = '';
            console.log('✓ Set grams: (empty)');
        }
    }
    
    // Set payment date
    const paymentDateInput = document.getElementById('paymentDate');
    if (!paymentDateInput) {
        console.error('Payment date input not found!');
    } else {
        if (payment.paymentDate) {
            // Payment date comes as YYYY-MM-DD from backend (LocalDate)
            // Set directly to date input which expects YYYY-MM-DD
            paymentDateInput.value = payment.paymentDate;
            formatDateToDDMMYYYY(paymentDateInput);
            console.log('✓ Set payment date:', payment.paymentDate);
        } else {
            paymentDateInput.value = '';
            console.log('✓ Set payment date: (empty)');
        }
    }
    
    // Set note1
    const note1Input = document.getElementById('note1');
    if (!note1Input) {
        console.error('Note1 input not found!');
    } else {
        note1Input.value = payment.note1 || '';
        if (payment.note1) {
            validateNote1(note1Input);
            console.log('✓ Set note1:', payment.note1);
        } else {
            console.log('✓ Set note1: (empty)');
        }
    }
    
    // Set note2
    const note2Input = document.getElementById('note2');
    if (!note2Input) {
        console.error('Note2 input not found!');
    } else {
        note2Input.value = payment.note2 || '';
        // Convert to uppercase when loading existing data
        if (note2Input.value) {
            convertNote2ToUppercase(note2Input);
        }
        console.log('✓ Set note2:', payment.note2 || '(empty)');
    }
    
    // Load existing receipt files
    existingReceiptFiles = [];
    receiptFileIdsToDelete = [];
    if (payment.receiptFiles && payment.receiptFiles.length > 0) {
        existingReceiptFiles = payment.receiptFiles.map(rf => ({
            id: rf.id,
            fileName: rf.fileName
        }));
        console.log('✓ Loaded existing receipt files:', existingReceiptFiles.length);
    }
    renderExistingReceiptFiles();
    
    console.log('=== Form population completed ===');
}

// Load persons for dropdown
async function loadPersonsForDropdown() {
    try {
        console.log('Loading persons for dropdown...');
        const response = await fetch('/api/persons');
        if (!response.ok) {
            throw new Error('Failed to load persons');
        }
        
        const persons = await response.json();
        console.log('Persons loaded:', persons.length);
        const personSelect = document.getElementById('personId');
        
        if (!personSelect) {
            console.error('Person select dropdown not found!');
            return;
        }
        
        // Clear existing options except the first one
        while (personSelect.options.length > 1) {
            personSelect.remove(1);
        }
        
        persons.forEach(person => {
            const option = document.createElement('option');
            option.value = person.id;
            option.textContent = person.name;
            personSelect.appendChild(option);
        });
        console.log('✓ Persons dropdown populated with', persons.length, 'persons');
        console.log('Person options:', Array.from(personSelect.options).map(opt => opt.value + ' - ' + opt.text));
    } catch (error) {
        console.error('Error loading persons:', error);
        showAlert('Error loading persons list. Please refresh the page.', 'error');
    }
}

// Toggle grams field based on item type
function toggleGramsField() {
    const itemTypeSelect = document.getElementById('itemType');
    const gramsGroup = document.getElementById('gramsGroup');
    const gramsInput = document.getElementById('grams');
    
    if (!itemTypeSelect || !gramsGroup || !gramsInput) return;
    
    const itemType = itemTypeSelect.value;
    if (itemType === 'GOLD') {
        gramsGroup.style.display = 'block';
        gramsInput.required = true;
    } else {
        gramsGroup.style.display = 'none';
        gramsInput.required = false;
        gramsInput.value = '';
    }
}

// Initialize item type handler
function initializeItemTypeHandler() {
    const itemTypeSelect = document.getElementById('itemType');
    if (itemTypeSelect) {
        toggleGramsField();
    }
}

// Initialize Note 1 character counter
function initializeNote1Counter() {
    const note1Input = document.getElementById('note1');
    if (note1Input) {
        validateNote1(note1Input);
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
        dateInput.setAttribute('data-formatted-date', formattedDate);
    }
}

// Initialize Date Picker with DD-MM-YYYY format
function initializeDatePicker() {
    const dateInput = document.getElementById('paymentDate');
    if (!dateInput) return;
    
    dateInput.addEventListener('change', function() {
        formatDateToDDMMYYYY(this);
    });
}

// Validate Receipt Number format
function validateReceiptNumber(input) {
    let value = input.value.toUpperCase();
    input.value = value;
    
    value = value.replace(/[^A-Z0-9]/g, '');
    input.value = value;
    
    if (value === '') {
        input.setCustomValidity('');
        return true;
    }
    
    if (value.length < 1 || value.length > 10) {
        input.setCustomValidity('Receipt number must be 1 to 10 characters long.');
        return false;
    }
    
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
    
    const charCount = value.length;
    
    if (value === '') {
        textarea.setCustomValidity('');
        return true;
    }
    
    if (charCount > 15) {
        textarea.value = value.substring(0, 15);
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

// Render existing receipt files with view and remove options
function renderExistingReceiptFiles() {
    const fileListDiv = document.getElementById('fileList');
    if (!fileListDiv) return;
    
    let html = '';
    
    // Display existing files (not marked for deletion)
    const remainingFiles = existingReceiptFiles.filter(rf => !receiptFileIdsToDelete.includes(rf.id));
    if (remainingFiles.length > 0) {
        html += '<div style="margin-top: 10px;"><strong>Existing Receipt Files:</strong>';
        remainingFiles.forEach(rf => {
            const fileName = (rf.fileName || 'File').replace(/</g, '&lt;').replace(/>/g, '&gt;');
            html += `<div style="margin: 8px 0; padding: 10px; background: #e8f4f8; border: 1px solid #bee5eb; border-radius: 4px; display: flex; justify-content: space-between; align-items: center;">
                <span style="flex: 1; color: #333; font-weight: 500;">${fileName}</span>
                <a href="/api/payments/receipt-files/${rf.id}" target="_blank" style="background: #3498db; color: white; border: none; padding: 6px 15px; border-radius: 4px; cursor: pointer; font-size: 12px; font-weight: 500; text-decoration: none; margin-right: 5px;">Download</a>
                <button type="button" onclick="removeExistingReceiptFile(${rf.id})" style="background: #e74c3c; color: white; border: none; padding: 6px 15px; border-radius: 4px; cursor: pointer; font-size: 12px; font-weight: 500;">Remove</button>
            </div>`;
        });
        html += '</div>';
    }
    
    // Display new files selected for upload
    if (typeof selectedReceiptFiles !== 'undefined' && selectedReceiptFiles.length > 0) {
        html += '<div style="margin-top: 15px;"><strong>New Files to Upload:</strong>';
        selectedReceiptFiles.forEach((file, index) => {
            const fileName = file.name.replace(/</g, '&lt;').replace(/>/g, '&gt;');
            html += `<div style="margin: 8px 0; padding: 10px; background: #f8f9fa; border: 1px solid #dee2e6; border-radius: 4px; display: flex; justify-content: space-between; align-items: center;">
                <span style="flex: 1; color: #333; font-weight: 500;">${fileName}</span>
                <span style="color: #666; margin: 0 10px; font-size: 12px;">(${(file.size / 1024).toFixed(2)} KB)</span>
                <button type="button" onclick="removeNewFile(${index})" style="background: #e74c3c; color: white; border: none; padding: 6px 15px; border-radius: 4px; cursor: pointer; font-size: 12px; font-weight: 500;">Remove</button>
            </div>`;
        });
        html += '</div>';
    }
    
    // Check total count
    const totalCount = remainingFiles.length + (typeof selectedReceiptFiles !== 'undefined' ? selectedReceiptFiles.length : 0);
    if (totalCount > 5) {
        html = '<div style="color: #e74c3c; margin-bottom: 10px; padding: 8px; background: #ffe6e6; border-radius: 4px;">⚠ Maximum 5 files allowed. Please remove some files first.</div>' + html;
    }
    
    fileListDiv.innerHTML = html;
}

// Remove existing receipt file (mark for deletion)
function removeExistingReceiptFile(receiptFileId) {
    if (!receiptFileIdsToDelete.includes(receiptFileId)) {
        receiptFileIdsToDelete.push(receiptFileId);
    }
    renderExistingReceiptFiles();
}

// Remove new file from upload list
function removeNewFile(index) {
    if (typeof selectedReceiptFiles !== 'undefined' && index >= 0 && index < selectedReceiptFiles.length) {
        selectedReceiptFiles.splice(index, 1);
        
        // Update the file input
        const receiptFilesInput = document.getElementById('receiptFiles');
        if (receiptFilesInput) {
            const dataTransfer = new DataTransfer();
            selectedReceiptFiles.forEach(file => {
                dataTransfer.items.add(file);
            });
            receiptFilesInput.files = dataTransfer.files;
            receiptFilesInput.value = '';
        }
    }
    renderExistingReceiptFiles();
}

// Update file list display
// Note: This function uses the global selectedReceiptFiles from app.js
function updateFileList() {
    const fileInput = document.getElementById('receiptFiles');
    
    if (!fileInput) return;
    
    // Use the global selectedReceiptFiles from app.js (declared there)
    if (typeof selectedReceiptFiles !== 'undefined') {
        const newFiles = Array.from(fileInput.files);
        
        // Check total count
        const remainingFiles = existingReceiptFiles.filter(rf => !receiptFileIdsToDelete.includes(rf.id));
        const totalCount = remainingFiles.length + selectedReceiptFiles.length + newFiles.length;
        
        if (totalCount > 5) {
            showAlert('Maximum 5 files allowed. Please remove some files first.', 'error');
            fileInput.value = '';
            renderExistingReceiptFiles();
            return;
        }
        
        // Add new files to existing list (avoid duplicates)
        newFiles.forEach(newFile => {
            const isDuplicate = selectedReceiptFiles.some(existingFile => 
                existingFile.name === newFile.name && existingFile.size === newFile.size
            );
            if (!isDuplicate) {
                selectedReceiptFiles.push(newFile);
            }
        });
        
        // Clear the input field display
        fileInput.value = '';
    } else {
        // Fallback if app.js hasn't loaded yet (shouldn't happen)
        window.selectedReceiptFiles = Array.from(fileInput.files);
    }
    
    renderExistingReceiptFiles();
}

// Submit update payment form
async function submitUpdatePaymentForm(event) {
    event.preventDefault();
    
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
    
    if (itemTypeValue === 'GOLD') {
        const gramsInput = document.getElementById('grams');
        if (!gramsInput || !gramsInput.value || parseFloat(gramsInput.value) <= 0) {
            showAlert('Please enter grams for GOLD', 'error');
            if (gramsInput) gramsInput.focus();
            return false;
        }
    }
    
    const receiptNumberInput = document.getElementById('receiptNumber');
    if (receiptNumberInput && receiptNumberInput.value.trim() !== '') {
        if (!validateReceiptNumber(receiptNumberInput)) {
            showAlert(receiptNumberInput.validationMessage || 'Invalid Receipt # format.', 'error');
            receiptNumberInput.focus();
            return false;
        }
    }
    
    const paymentDateInput = document.getElementById('paymentDate');
    let paymentDateValue = null;
    if (paymentDateInput && paymentDateInput.value) {
        const formattedDate = paymentDateInput.getAttribute('data-formatted-date');
        if (formattedDate) {
            paymentDateValue = formattedDate;
        } else {
            const date = new Date(paymentDateInput.value + 'T00:00:00');
            const day = String(date.getDate()).padStart(2, '0');
            const month = String(date.getMonth() + 1).padStart(2, '0');
            const year = date.getFullYear();
            paymentDateValue = `${day}-${month}-${year}`;
        }
    }
    
    const note1Input = document.getElementById('note1');
    if (note1Input && note1Input.value.trim() !== '') {
        if (!validateNote1(note1Input)) {
            showAlert(note1Input.validationMessage || 'Note 1 must be maximum 15 characters.', 'error');
            note1Input.focus();
            return false;
        }
    }
    
    const formData = new FormData();
    const paymentId = document.getElementById('paymentId').value;
    formData.append('personId', document.getElementById('personId').value);
    formData.append('type', document.getElementById('paymentType').value);
    formData.append('amount', document.getElementById('amount').value);
    
    if (receiptNumberInput && receiptNumberInput.value.trim() !== '') {
        formData.append('receiptNumber', receiptNumberInput.value.trim().toUpperCase());
    }
    
    if (paymentDateValue) {
        formData.append('paymentDate', paymentDateValue);
    }
    
    if (note1Input && note1Input.value.trim() !== '') {
        formData.append('note1', note1Input.value.trim());
    }
    
    const note2Input = document.getElementById('note2');
    if (note2Input && note2Input.value.trim() !== '') {
        formData.append('note2', note2Input.value.trim());
    }
    
    const statusInput = document.getElementById('status');
    if (statusInput && statusInput.value.trim() !== '') {
        formData.append('status', statusInput.value.trim());
    }
    
    formData.append('itemType', itemTypeValue);
    
    if (itemTypeValue === 'GOLD') {
        const gramsInput = document.getElementById('grams');
        if (gramsInput && gramsInput.value) {
            formData.append('grams', gramsInput.value);
        }
    }
    
    const receiptFilesInput = document.getElementById('receiptFiles');
    
    // Check total file count (existing files not deleted + new files)
    const remainingFiles = existingReceiptFiles.filter(rf => !receiptFileIdsToDelete.includes(rf.id));
    const newFileCount = (typeof selectedReceiptFiles !== 'undefined' ? selectedReceiptFiles.length : 0);
    const totalCount = remainingFiles.length + newFileCount;
    
    if (totalCount > 5) {
        showAlert('Maximum 5 receipt files allowed. Please remove some files first.', 'error');
        if (receiptFilesInput) receiptFilesInput.focus();
        return false;
    }
    
    // Append new files to upload
    if (newFileCount > 0) {
        const filesToAppend = (typeof selectedReceiptFiles !== 'undefined' && selectedReceiptFiles.length > 0) 
            ? selectedReceiptFiles 
            : Array.from(receiptFilesInput.files);
        
        filesToAppend.forEach(file => {
            formData.append('receiptFiles', file);
        });
    }
    
    // Append receipt file IDs to delete
    if (receiptFileIdsToDelete.length > 0) {
        receiptFileIdsToDelete.forEach(fileId => {
            formData.append('receiptFileIdsToDelete', fileId);
        });
    }
    
    try {
        const response = await fetch(`/api/payments/${paymentId}`, {
            method: 'PUT',
            body: formData
        });
        
        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || 'Failed to update payment');
        }
        
        const updatedPayment = await response.json();
        showAlert('Payment updated successfully!', 'success');
        
        // Redirect to person detail page after 1 second
        setTimeout(() => {
            window.location.href = `/person/${updatedPayment.personId}`;
        }, 1000);
        
    } catch (error) {
        console.error('Error updating payment:', error);
        showAlert('Error updating payment. Please try again.', 'error');
    }
    
    return false;
}

