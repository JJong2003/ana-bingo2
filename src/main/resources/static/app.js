let teamsData = [];

window.onload = async () => {
    await fetchAllData();
    // 10초마다 자동으로 데이터를 새로고침 (현장 실시간 반영)
    setInterval(fetchAllData, 10000);
};

function parseSafeDate(dt) {
    if (!dt) return new Date();
    if (Array.isArray(dt)) {
        // Spring Boot가 배열 [연, 월, 일, 시, 분, 초] 로 보낼 때 대응 (JS는 월이 0부터 시작)
        return new Date(dt[0], dt[1] - 1, dt[2], dt[3] || 0, dt[4] || 0, dt[5] || 0);
    }
    return new Date(dt);
}

async function fetchAllData() {
    try {
        const [teamsRes, suddenRes] = await Promise.all([
            fetch('/api/teams'),
            fetch('/api/sudden-missions')
        ]);

        if (teamsRes.ok) teamsData = await teamsRes.json();

        let allSuddenMissions = [];
        if (suddenRes.ok) allSuddenMissions = await suddenRes.json();

        // parseSafeDate 함수로 진행 중(Active) / 마감(Closed) 미션 분류
        const now = new Date();
        const activeMissions = allSuddenMissions.filter(m => parseSafeDate(m.closeDateTime) > now);
        const closedMissions = allSuddenMissions.filter(m => parseSafeDate(m.closeDateTime) <= now);

        renderSuddenMissions(activeMissions); // 상단 전광판 영역
        renderClosedMissions(closedMissions); // 하단 아카이브 영역
        renderDashboard();

        // 모달창이 열려있을 경우 데이터 실시간 갱신
        const overlay = document.getElementById('modal-overlay');
        if (!overlay.classList.contains('hidden')) {
            const currentTeamName = document.getElementById('modal-title').innerText.replace(' 빙고판', '');
            const teamIndex = teamsData.findIndex(t => t.name === currentTeamName);
            if (teamIndex !== -1) openModal(teamIndex, false);
        }
    } catch (e) { console.error('데이터 로드 실패:', e); }
}


// 진행 중인 돌발 미션 렌더링 (상단)
function renderSuddenMissions(missions) {
    const container = document.getElementById('sudden-missions-container');
    if (!container) return;
    container.innerHTML = '';
    if (missions.length === 0) return;

    let html = `<h2 class="section-title-active">⚡ 현재 진행 중인 타임어택 미션</h2>`;
    missions.forEach(m => { html += createSuddenMissionCard(m, true); });
    container.innerHTML = html;
}

// 종료된 돌발 미션 렌더링 (하단)
function renderClosedMissions(missions) {
    const container = document.getElementById('closed-missions-container');
    if (!container) return;
    container.innerHTML = '';
    if (missions.length === 0) return;

    let html = `<h2 class="section-title-closed">📜 종료된 돌발 미션 기록</h2>`;
    missions.sort((a, b) => new Date(b.closeDateTime) - new Date(a.closeDateTime));
    missions.forEach(m => { html += createSuddenMissionCard(m, false); });
    container.innerHTML = html;
}

// 미션 카드 UI 생성 공통 함수 (코멘트, 성공조 포함)
function createSuddenMissionCard(m, isActive) {
    let clearedHtml = '';
    if (m.clearedTeams && m.clearedTeams.length > 0) {
        clearedHtml = `<div class="clear-status-public">
            <span class="clear-badge-public">Clear!</span>
            <span class="clear-text-public">${m.clearedTeams.join(', ')} 성공! 🎉</span>
        </div>`;
    } else {
        clearedHtml = isActive ? `<div class="not-cleared-public">아직 성공한 조가 없습니다. 서두르세요! 🏃‍♂️</div>` : '';
    }

    const closeDate = parseSafeDate(m.closeDateTime);
    const timeStr = `${closeDate.getMonth()+1}월 ${closeDate.getDate()}일 ${closeDate.getHours().toString().padStart(2,'0')}:${closeDate.getMinutes().toString().padStart(2,'0')}`;

    const cardClass = isActive ? 'public-sudden-card' : 'public-closed-card';
    const badgeClass = isActive ? 'time-badge active' : 'time-badge closed';
    const titleClass = isActive ? 'sudden-card-title' : 'sudden-card-title closed';
    const badgeText = isActive ? `⏳ ${timeStr} 마감` : `🏁 ${timeStr} 종료`;

    let commentHtml = '';
    if (m.adminComment && m.adminComment.trim() !== '') {
        const commentClass = isActive ? 'admin-comment active' : 'admin-comment closed';
        commentHtml = `<div class="${commentClass}"><strong>💡 운영진 안내:</strong><br>${m.adminComment.replace(/\n/g, '<br>')}</div>`;
    }

    return `
        <div class="${cardClass}">
            <div class="${badgeClass}">${badgeText}</div>
            <div class="sudden-card-header">
                <h3 class="${titleClass}">${m.content} <span class="score-badge">+${m.score}점</span></h3>
            </div>
            ${commentHtml}
            ${clearedHtml}
        </div>`;
}

// 대시보드 렌더링 (순서 고정)
function renderDashboard() {
    const dashboard = document.getElementById('dashboard');
    if (!dashboard) return;
    dashboard.innerHTML = '';

    //  1. 전체 조의 점수를 뽑아내서 내림차순(높은 순)으로 고유 점수 랭킹 만들기
    const uniqueScores = [...new Set(teamsData.map(t => t.totalScore))]
        .sort((a, b) => b - a);

    teamsData.forEach((team, index) => {
        const card = document.createElement('div');
        card.className = 'team-card';
        card.onclick = () => openModal(index);

        //  2. 현재 조의 점수가 1, 2등 점수에 해당하는지 검사 (3등 삭제, 딱 2등까지만!)
        let rankBadgeHtml = '';
        if (team.totalScore > 0) {
            if (team.totalScore === uniqueScores[0]) {
                card.classList.add('first-place');
                rankBadgeHtml = `<div class="rank-badge rank-1">🥇 1등</div>`;
            } else if (team.totalScore === uniqueScores[1]) {
                card.classList.add('second-place');
                rankBadgeHtml = `<div class="rank-badge rank-2">🥈 2등</div>`;
            }
            // 3등도 필요하면
            else if (team.totalScore === uniqueScores[2]) {
                  card.classList.add('third-place');
                  rankBadgeHtml = `<div class="rank-badge rank-3">🥉 3등</div>`;
            }
        }

        // 3. 카드 내부에 뱃지와 데이터 렌더링
        card.innerHTML = `
                ${rankBadgeHtml}
                <h3>${team.name}</h3>
                <div class="stats">
                    <p>🔥 빙고: <strong>${team.bingoCount}줄</strong></p>
                    <p>🚀 진행률: <strong>${team.progressRate}%</strong></p>
                    <p style="margin-bottom: 2px;">💯 총점: <strong style="color: #e74c3c;">${team.totalScore}점</strong></p>
                    <p class="stats-sub">ㄴ 🎯 빙고: ${team.bingoScore}점 / ⚡ 돌발: ${team.suddenScore}점</p>
                </div>
                <div class="progress-bar-bg">
                    <div class="progress-bar-fill" style="width: ${team.progressRate}%;"></div>
                </div>`;
            dashboard.appendChild(card);
        });
}

// 모달창 및 기타 유틸리티 (기존 로직 동일)
function openModal(teamIndex, showOverlay = true) {
    const team = teamsData[teamIndex];
    document.getElementById('modal-title').innerText = `${team.name} 빙고판`;
    document.getElementById('modal-bingo-count').innerText = `🔥 빙고: ${team.bingoCount}줄`;
    document.getElementById('modal-progress').innerText = `🚀 진행률: ${team.progressRate}%`;
    document.getElementById('modal-score').innerHTML = `💯 총점: ${team.totalScore}점 <span class="modal-score-sub">(빙고 ${team.bingoScore} / 돌발 ${team.suddenScore})</span>`;

    const board = document.getElementById('bingo-board');
    board.innerHTML = '';

    team.cells.forEach(cell => {
        const cellDiv = document.createElement('div');
        cellDiv.className = 'bingo-cell';
        const contentSpan = document.createElement('span');
        contentSpan.innerText = cell.missionContent;
        cellDiv.appendChild(contentSpan);

        if (cell.completed) {
            cellDiv.classList.add('completed');
        } else if (cell.missionContent.includes('🔒')) {
            cellDiv.classList.add('dark-locked'); // 🔥 인라인 스타일 대신 클래스 부여!
        }
        board.appendChild(cellDiv);
    });

    if (showOverlay) document.getElementById('modal-overlay').classList.remove('hidden');
}

function closeModal() { document.getElementById('modal-overlay').classList.add('hidden'); }
document.getElementById('modal-overlay').addEventListener('click', function(e) { if (e.target === this) closeModal(); });