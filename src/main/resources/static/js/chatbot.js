// Chatbot JavaScript - Handles all chatbot interactions

// Toggle chatbot visibility
function toggleChatbot() {
    const container = document.getElementById('chatbotContainer');
    const btn = document.getElementById('chatbotToggleBtn');
    
    if (container.style.display === 'none') {
        container.style.display = 'flex';
        btn.style.boxShadow = '0 6px 20px rgba(102, 126, 234, 0.6)';
        // Clear badge when opened
        hideChatbotBadge();
        // Focus input field
        setTimeout(() => {
            document.getElementById('chatbotInput').focus();
        }, 200);
    } else {
        container.style.display = 'none';
        btn.style.boxShadow = '0 4px 12px rgba(102, 126, 234, 0.4)';
    }
}

// Send message from input
function sendMessage(event) {
    event.preventDefault();
    
    const input = document.getElementById('chatbotInput');
    const message = input.value.trim();
    
    if (!message) return;
    
    // Show loading state
    input.disabled = true;
    const sendBtn = document.querySelector('.chatbot-send-btn');
    const originalBtnHTML = sendBtn.innerHTML;
    sendBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i>';
    
    // Add user message to chat
    addMessageToChat(message, 'user');
    input.value = '';
    
    // Send to backend
    fetch('/api/chatbot/message', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify({ message: message })
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            // Add bot response to chat
            addMessageToChat(data.botResponse, 'bot');
            // Hide suggestions after first message
            const suggestions = document.getElementById('chatbotSuggestions');
            if (suggestions) {
                suggestions.style.display = 'none';
            }
        } else {
            addMessageToChat('Sorry, I couldn\'t understand that. Please try again.', 'bot');
        }
    })
    .catch(error => {
        console.error('Error:', error);
        addMessageToChat('Sorry, there was an error. Please try again later.', 'bot');
    })
    .finally(() => {
        input.disabled = false;
        sendBtn.innerHTML = originalBtnHTML;
        input.focus();
    });
}

// Send quick question
function sendQuickQuestion(question) {
    const input = document.getElementById('chatbotInput');
    input.value = question;
    
    // Trigger send
    const form = document.querySelector('.chatbot-input-form');
    const submitEvent = new Event('submit', { bubbles: true, cancelable: true });
    form.dispatchEvent(submitEvent);
}

// Add message to chat display
function addMessageToChat(message, sender) {
    const messagesContainer = document.getElementById('chatbotMessages');
    
    // Remove welcome message if it exists
    const welcomeMsg = messagesContainer.querySelector('.bot-message');
    if (welcomeMsg && welcomeMsg.textContent.includes('Hi there')) {
        welcomeMsg.remove();
    }
    
    // Create message element
    const messageDiv = document.createElement('div');
    messageDiv.className = `chatbot-message ${sender}-message`;
    
    // Format message content with line breaks
    const formattedMessage = formatMessageContent(message);
    
    const contentDiv = document.createElement('div');
    contentDiv.className = 'message-content';
    contentDiv.innerHTML = formattedMessage;
    
    // Add time stamp
    const timeSpan = document.createElement('span');
    timeSpan.className = 'message-time';
    timeSpan.textContent = getCurrentTime();
    
    messageDiv.appendChild(contentDiv);
    messageDiv.appendChild(timeSpan);
    
    messagesContainer.appendChild(messageDiv);
    
    // Auto-scroll to bottom
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
}

// Format message content with proper HTML
function formatMessageContent(message) {
    // Convert line breaks to <br> tags
    let formatted = message
        .replace(/\n/g, '<br>')
        .replace(/• /g, '<span style="color: #667eea;">•</span> ')
        .replace(/\n\n/g, '<br><br>');
    
    // Highlight emoji and important text
    formatted = formatted.replace(/^(📧|📞|💬|🏢|✅|❌|💡|⭐|🎯|📌|👋|🅿️|💳|⭐|📞|❓)/gm, '$1');
    
    return formatted;
}

// Get current time in HH:MM format
function getCurrentTime() {
    const now = new Date();
    const hours = String(now.getHours()).padStart(2, '0');
    const minutes = String(now.getMinutes()).padStart(2, '0');
    return `${hours}:${minutes}`;
}

// Show FAQ modal
function showFAQ() {
    const faqModal = new bootstrap.Modal(document.getElementById('faqModal'));
    loadFAQ();
    faqModal.show();
}

// Load and display FAQ
function loadFAQ() {
    const faqContent = document.getElementById('faqContent');
    faqContent.innerHTML = '<div class="text-center"><div class="spinner-border text-primary" role="status"></div></div>';
    
    fetch('/api/chatbot/faq', {
        method: 'GET',
        headers: {
            'Content-Type': 'application/json',
        }
    })
    .then(response => response.json())
    .then(data => {
        if (data.success && data.faqs) {
            let html = '';
            
            for (const [category, questions] of Object.entries(data.faqs)) {
                html += `
                    <div class="faq-category">
                        <div class="faq-category-title">${category}</div>
                `;
                
                questions.forEach(question => {
                    html += `
                        <div class="faq-item" onclick="sendQuickQuestion('${question.replace(/'/g, "\\'")}')">
                            <div class="faq-question">❓ ${question}</div>
                        </div>
                    `;
                });
                
                html += '</div>';
            }
            
            faqContent.innerHTML = html;
        } else {
            faqContent.innerHTML = '<p>Failed to load FAQ. Please try again.</p>';
        }
    })
    .catch(error => {
        console.error('Error loading FAQ:', error);
        faqContent.innerHTML = '<p>Error loading FAQ. Please try again.</p>';
    });
}

// Show badge notification
function showChatbotBadge() {
    const badge = document.getElementById('chatbotBadge');
    if (badge) {
        badge.style.display = 'flex';
    }
}

// Hide badge notification
function hideChatbotBadge() {
    const badge = document.getElementById('chatbotBadge');
    if (badge) {
        badge.style.display = 'none';
    }
}

// Search FAQ
function searchFAQ(query) {
    if (!query.trim()) return;
    
    fetch(`/api/chatbot/search?query=${encodeURIComponent(query)}`, {
        method: 'GET',
        headers: {
            'Content-Type': 'application/json',
        }
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            addMessageToChat(data.result, 'bot');
        }
    })
    .catch(error => {
        console.error('Error searching FAQ:', error);
    });
}

// Initialize chatbot when page loads
document.addEventListener('DOMContentLoaded', function() {
    // Make sure chatbot is properly initialized
    const chatbotContainer = document.getElementById('chatbotContainer');
    if (chatbotContainer && chatbotContainer.style.display !== 'none') {
        chatbotContainer.style.display = 'none';
    }
    
    // Add keyboard shortcut (Ctrl+Shift+K to open chatbot)
    document.addEventListener('keydown', function(event) {
        if (event.ctrlKey && event.shiftKey && event.key === 'K') {
            event.preventDefault();
            toggleChatbot();
        }
    });
});

// Handle Enter key in input
document.addEventListener('keydown', function(event) {
    const chatbotInput = document.getElementById('chatbotInput');
    if (event.key === 'Enter' && document.activeElement === chatbotInput) {
        event.preventDefault();
        sendMessage(event);
    }
});

// Close chatbot when pressing Escape
document.addEventListener('keydown', function(event) {
    if (event.key === 'Escape') {
        const chatbotContainer = document.getElementById('chatbotContainer');
        if (chatbotContainer && chatbotContainer.style.display !== 'none') {
            toggleChatbot();
        }
    }
});
