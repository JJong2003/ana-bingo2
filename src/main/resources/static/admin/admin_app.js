let teamsData = [];

window.onload = async () => {
    await fetchTeamsData();
};

async function fetchTeamsData() {
    try {
        const response = await fetch('/api/teams');
        teamsData = await response.json();
        renderDashboard();
    } catch (error) {
        console.error('데이터 로드 실패:', error);
    }
}

function renderDashboard() {
    const dashboard = document.getElementById('dashboard');
    dashboard.innerHTML = '';

    teamsData.forEach((team, index) => {
        const card = document.createElement('div');
        card.className = 'team-card';
        card.onclick = () => openModal(index);

        card.innerHTML = `
            <h3>${team.name}</h3>
            <div class="stats">
                <p>🔥 빙고: <strong>${team.bingoCount}줄</strong></p>
                <p>🚀 진행률: <strong>${team.progressRate}%</strong></p>
                <p>💯 총점: <strong style="color: #e74c3c;">${team.totalScore}점</strong></p>
            </div>
            <div class="progress-bar-bg">
                <div class="progress-bar-fill" style="width: ${team.progressRate}%; background-color: #e74c3c;"></div>
            </div>
        `;
        dashboard.appendChild(card);
    });
}

function openModal(teamIndex) {
    const team = teamsData[teamIndex];

    document.getElementById('modal-title').innerText = `${team.name} 빙고판 (관리자)`;
    document.getElementById('modal-bingo-count').innerText = `🔥 빙고: ${team.bingoCount}줄`;
    document.getElementById('modal-progress').innerText = `🚀 진행률: ${team.progressRate}%`;
    document.getElementById('modal-score').innerText = `💯 총점: ${team.totalScore}점`;

    const board = document.getElementById('bingo-board');
    board.innerHTML = '';

    team.cells.forEach(cell => {
        const cellDiv = document.createElement('div');
        cellDiv.className = 'bingo-cell admin-clickable';

        // 💡 UI 깨짐을 막는 핵심: span 태그 안에 텍스트 넣기
        const contentSpan = document.createElement('span');
        contentSpan.innerText = cell.missionContent;
        cellDiv.appendChild(contentSpan);

        if (cell.completed) {
            cellDiv.classList.add('completed');
        } else if (cell.missionContent === '?') {
            cellDiv.classList.add('hidden-mission');
            contentSpan.innerText = ""; // ? 일 때는 글자 숨기기
        }

        // 클릭 이벤트
        cellDiv.onclick = async () => {
            await toggleCellStatus(cell.id, teamIndex);
        };

        board.appendChild(cellDiv);
    });

    document.getElementById('modal-overlay').classList.remove('hidden');
}

async function toggleCellStatus(cellId, teamIndex) {
    try {
        const response = await fetch(`/api/admin/cells/${cellId}/toggle`, { method: 'POST' });
        if (response.ok) {
            await fetchTeamsData();
            openModal(teamIndex);
        } else if (response.status === 403) {
            alert('로그인 세션이 만료되었습니다.');
            window.location.href = '/admin/login.html';
        }
    } catch (error) {
        console.error('API 호출 에러:', error);
    }
}

function closeModal() {
    document.getElementById('modal-overlay').classList.add('hidden');
}

document.getElementById('modal-overlay').addEventListener('click', function(e) {
    if (e.target === this) closeModal();
});