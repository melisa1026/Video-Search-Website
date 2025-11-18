document.addEventListener("DOMContentLoaded", () => {
    const searchInput = document.getElementById("search-input");
    const searchButton = document.getElementById("search-button");
    const statusEl = document.getElementById("status");
    const resultsContainer = document.getElementById("results");

    let socket;

    // Establish WebSocket connection
    function connectWebSocket() {
        socket = new WebSocket("ws://localhost:9000/ws");

        socket.onopen = () => {
            statusEl.textContent = "Connected";
            statusEl.style.color = "green";
            console.log("WebSocket connected");
        };

        socket.onmessage = (event) => {
            console.log("Message received from server:", event.data);

            const data = JSON.parse(event.data);

            // Add new search result to the results container
            const resultId = `result-${data.videoId}`;
            if (!document.getElementById(resultId)) {
                const resultDiv = document.createElement("div");
                resultDiv.id = resultId;
                resultDiv.style.border = "1px solid #ccc";
                resultDiv.style.padding = "10px";
                resultDiv.style.marginBottom = "10px";
                resultDiv.style.borderRadius = "5px";
                resultDiv.innerHTML = `
                    <p><strong>${data.title}</strong></p>
                    <a href="${data.url}" target="_blank">${data.url}</a>
                `;
                resultsContainer.appendChild(resultDiv);
            }
        };

        socket.onclose = () => {
            statusEl.textContent = "Disconnected";
            statusEl.style.color = "red";
            console.log("WebSocket closed");
        };

        socket.onerror = (error) => {
            console.error("WebSocket error:", error);
        };
    }

    // Send search query to WebSocket
    function sendSearchQuery(query) {
        if (socket && socket.readyState === WebSocket.OPEN) {
            socket.send(JSON.stringify({ query }));
            console.log("Search query sent:", query);
        } else {
            alert("WebSocket connection is not established.");
        }
    }

    // Event listener for the search button
    searchButton.addEventListener("click", () => {
        const query = searchInput.value.trim();
        if (query) {
            sendSearchQuery(query);
        }
    });

    // Initialize WebSocket connection
    connectWebSocket();
});
