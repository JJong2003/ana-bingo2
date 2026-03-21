let teamsData = []; // 서버에서 받아온 전체 조 데이터를 저장할 변수

// 1. 페이지가 로드되면 서버에서 데이터를 가져옴
window.onload = async () => {
    await fetchTeamsData();
};

async function fetchTeamsData() {
    try {
        const response = await fetch('/api/teams');
        if (!response.ok) {
            throw new Error('데이터 요청 실패');
        }
        teamsData = await response.json();
        renderDashboard(); // 데이터 받아오면 대시보드 그리기
    } catch (error) {
        console.error('데이터를 불러오는데 실패했습니다:', error);
        alert('서버와 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.');
    }
}

// 2. 대시보드(조 카드) 렌더링
function renderDashboard() {
    const dashboard = document.getElementById('dashboard');
    dashboard.innerHTML = ''; // 초기화

    const maxScore = Math.max(...teamsData.map(team => team.totalScore));

    teamsData.forEach((team, index) => {
        const card = document.createElement('div');
        card.className = 'team-card';

        // 💡 1등 조 하이라이트 클래스 부여
        if (maxScore > 0 && team.totalScore === maxScore) {
            card.classList.add('first-place');
        }

        card.onclick = () => openModal(index); // 클릭하면 해당 조의 모달 열기

        card.innerHTML = `
            <h3>${team.name}</h3>
            <div class="stats">
                <p>🔥 빙고: <strong>${team.bingoCount}줄</strong></p>
                <p>🚀 진행률: <strong>${team.progressRate}%</strong></p>
                <p>💯 총점: <strong style="color: #27ae60;">${team.totalScore}점</strong></p>
            </div>
            <div class="progress-bar-bg">
                <div class="progress-bar-fill" style="width: ${team.progressRate}%;"></div>
            </div>
        `;
        dashboard.appendChild(card);
    });
}

// 3. 모달창(5x5 빙고판) 열기
function openModal(teamIndex) {
    const team = teamsData[teamIndex];

    document.getElementById('modal-title').innerText = `${team.name} 빙고판`;
    document.getElementById('modal-bingo-count').innerText = `🔥 빙고: ${team.bingoCount}줄`;
    document.getElementById('modal-progress').innerText = `🚀 진행률: ${team.progressRate}%`;
    document.getElementById('modal-score').innerText = `💯 총점: ${team.totalScore}점`;

    const board = document.getElementById('bingo-board');
    board.innerHTML = '';

    team.cells.forEach(cell => {
        const cellDiv = document.createElement('div');

        // 기본 CSS 클래스
        cellDiv.className = 'bingo-cell';

        // 실제 미션 내용을 감싸는 span 태그 (비공개 시 숨기기 위함)
        const contentSpan = document.createElement('span');
        contentSpan.innerText = cell.missionContent;
        cellDiv.appendChild(contentSpan);

        // 상태별 CSS 클래스 추가
        if (cell.completed) {
            cellDiv.classList.add('completed');
        } else if (cell.missionContent === '?') {
            cellDiv.classList.add('hidden-mission');
            // '?' 일 때는 span 내부 텍스트를 지우고 클래스 자체로 '?' 표시
            contentSpan.innerText = "";
        }

        board.appendChild(cellDiv);
    });

    // 모달창 띄우기
    document.getElementById('modal-overlay').classList.remove('hidden');
}

// 4. 모달창 닫기 (오버레이 클릭 시에도 닫히게)
function closeModal() {
    document.getElementById('modal-overlay').classList.add('hidden');
}

document.getElementById('modal-overlay').addEventListener('click', function(e) {
    if (e.target === this) {
        closeModal();
    }
});