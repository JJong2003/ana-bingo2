let teamsData = []; // 동적으로 불러온 조 목록을 저장할 배열

window.onload = async () => {
    // 등록 시 편의를 위해 오늘 날짜/시간으로 입력창 기본값 세팅
    const now = new Date();
    now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
    const nowStr = now.toISOString().slice(0, 16);
    document.getElementById('new-open').value = nowStr;

    // 마감시간은 기본 1시간 뒤로 세팅
    now.setHours(now.getHours() + 1);
    document.getElementById('new-close').value = now.toISOString().slice(0, 16);

    // 화면이 로드될 때 조 목록을 먼저 가져오고, 그 다음 돌발 미션
    await fetchTeamsList();
    await fetchSuddenMissions();
};

// (맨 처음 실행) 서버에서 현재 생성된 전체 조 목록을 동적으로 가져오는 함수
async function fetchTeamsList() {
    try {
        const res = await fetch('/api/admin/teams');
        if (res.ok) {
            teamsData = await res.json();
        }
    } catch (e) {
        console.error('팀 목록 조회 실패:', e);
    }
}

// 목록 조회 및 표 그리기
async function fetchSuddenMissions() {
    try {
        const res = await fetch('/api/admin/sudden-missions');
        if (!res.ok) {
            if(res.status === 403) { alert("로그인 세션 만료"); window.location.href="login.html"; return; }
            throw new Error('조회 실패');
        }

        const missions = await res.json();
        const container = document.getElementById('sudden-list-container');

        if (missions.length === 0) {
            container.innerHTML = '<p style="text-align:center; color:#7f8c8d; padding:20px; background:#ecf0f1; border-radius:8px;">등록된 돌발 미션이 없습니다.</p>';
            return;
        }

        // 💡 동적으로 가져온 조 목록으로 <option> 태그들을 미리 만들어둡니다.
        let teamOptionsHtml = '<option value="">-- 조 선택 --</option>';
        teamsData.forEach(team => {
            teamOptionsHtml += `<option value="${team.id}">${team.name}</option>`;
        });

        let html = `
            <table class="admin-table">
                <thead>
                    <tr>
                        <th class="center" style="width: 40px;">ID</th>
                        <th>미션 내용 / 코멘트</th>
                        <th style="width: 80px;">점수</th>
                        <th style="width: 140px;">오픈 시간</th>
                        <th style="width: 140px;">마감 시간</th>
                        <th class="center" style="width: 100px;">관리</th>
                    </tr>
                </thead>
            <tbody>`;

        missions.forEach(m => {
            let clearedHtml = '';
            if (m.clearedTeams && m.clearedTeams.length > 0) {
                m.clearedTeams.forEach(ct => {
                    clearedHtml += `<span class="success-badge-admin">${ct.teamName} <span onclick="cancelScore(${m.id}, ${ct.teamId})" title="점수 취소">❌</span></span>`;
                });
            } else {
                clearedHtml = '<span class="no-success-text">아직 성공한 조가 없습니다.</span>';
            }

            html += `
                <tr>
                    <td class="center">${m.id}</td>
                    <td>
                        <div class="success-status-box">
                            <span class="success-status-title">✅ 성공 현황</span>
                            ${clearedHtml}
                        </div>
                        <input type="text" id="s-content-${m.id}" value="${m.content}" class="admin-input-full">
                        <textarea id="s-comment-${m.id}" rows="2" class="admin-input-full" placeholder="코멘트">${m.adminComment || ''}</textarea>
                    </td>
                    <td><input type="number" id="s-score-${m.id}" value="${m.score}" class="admin-input-full"></td>
                    <td><input type="datetime-local" id="s-open-${m.id}" value="${m.openDateTime}" class="admin-input-full"></td>
                    <td><input type="datetime-local" id="s-close-${m.id}" value="${m.closeDateTime}" class="admin-input-full"></td>
                    <td class="center">
                        <div class="team-select-box">
                            <span>🏆 팀 선택</span>
                            <select id="s-team-select-${m.id}">${teamOptionsHtml}</select>
                            <button onclick="grantScore(${m.id})" class="btn btn-orange btn-sm btn-full">점수 쏘기</button>
                        </div>
                        <div class="flex-actions">
                            <button onclick="closeMissionEarly(${m.id})" class="btn btn-purple btn-sm" style="flex:1;" title="즉시 마감">마감</button>
                            <button onclick="updateSuddenMission(${m.id})" class="btn btn-blue btn-sm" style="flex:1;">수정</button>
                            <button onclick="deleteSuddenMission(${m.id})" class="btn btn-red btn-sm" style="flex:1;">삭제</button>
                        </div>
                    </td>
                </tr>`;
        });
        html += `</tbody></table>`;
        container.innerHTML = html;

    } catch (e) { console.error(e); }
}

// 특정 조에게 돌발 미션 점수 부여 로직 (추가됨)
async function grantScore(missionId) {
    const selectBox = document.getElementById(`s-team-select-${missionId}`);
    const teamId = selectBox.value;
    const teamName = selectBox.options[selectBox.selectedIndex].text;

    if (!teamId) { alert("점수를 부여할 조를 선택해주세요!"); return; }

    if(!confirm(`${teamName}에게 이 미션 클리어 점수를 부여하시겠습니까?`)) return;

    try {
        const res = await fetch(`/api/admin/sudden-missions/${missionId}/grant/${teamId}`, { method: 'POST' });
        const msg = await res.text();
        alert(msg);

        if (res.ok) {
            selectBox.value = ''; // 성공하면 셀렉트 박스 초기화
        }
    } catch (e) { console.error(e); }
}

// 신규 돌발 미션 추가
async function addSuddenMission() {
    const content = document.getElementById('new-content').value;
    const score = document.getElementById('new-score').value;
    const openDateTime = document.getElementById('new-open').value;
    const closeDateTime = document.getElementById('new-close').value;
    const adminComment = document.getElementById('new-comment').value;

    if (!content || !openDateTime || !closeDateTime) {
        alert("미션 내용, 오픈 시간, 마감 시간은 필수입니다."); return;
    }

    try {
        const res = await fetch('/api/admin/sudden-missions', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ content, score: parseInt(score), openDateTime, closeDateTime, adminComment })
        });
        const msg = await res.text();
        alert(msg);
        if (res.ok) {
            document.getElementById('new-content').value = '';
            document.getElementById('new-comment').value = '';
            fetchSuddenMissions(); // 표 새로고침
        }
    } catch (e) { console.error(e); }
}

// 수정 API
async function updateSuddenMission(id) {
    const content = document.getElementById(`s-content-${id}`).value;
    const score = document.getElementById(`s-score-${id}`).value;
    const openDateTime = document.getElementById(`s-open-${id}`).value;
    const closeDateTime = document.getElementById(`s-close-${id}`).value;
    const adminComment = document.getElementById(`s-comment-${id}`).value;

    try {
        const res = await fetch(`/api/admin/sudden-missions/${id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ content, score: parseInt(score), openDateTime, closeDateTime, adminComment })
        });
        const msg = await res.text();
        alert(msg);
        if (res.ok) fetchSuddenMissions();
    } catch (e) { console.error(e); }
}

// 삭제 API (DB에서 날아가지 않고 비활성화 처리됨)
async function deleteSuddenMission(id) {
    if(!confirm("이 돌발 미션을 삭제(비활성화)하시겠습니까?")) return;
    try {
        const res = await fetch(`/api/admin/sudden-missions/${id}`, { method: 'DELETE' });
        const msg = await res.text();
        alert(msg);
        if (res.ok) fetchSuddenMissions();
    } catch (e) { console.error(e); }
}

// 특정 조 점수 회수(취소) 함수
async function cancelScore(missionId, teamId) {
    if(!confirm("해당 조의 미션 클리어 기록을 삭제하고 점수를 회수하시겠습니까?")) return;

    try {
        const res = await fetch(`/api/admin/sudden-missions/${missionId}/grant/${teamId}`, { method: 'DELETE' });
        const msg = await res.text();
        alert(msg);
        if (res.ok) {
            fetchSuddenMissions(); // 뱃지 새로고침
        }
    } catch (e) { console.error(e); }
}

// 돌발 미션 즉시 마감 (마감시간을 현재로 당김)
async function closeMissionEarly(id) {
    if(!confirm("이 돌발 미션을 지금 즉시 마감하시겠습니까?\n(마감 시간이 현재 시간으로 변경되며 참가자 화면에서 사라집니다)")) return;

    try {
        const res = await fetch(`/api/admin/sudden-missions/${id}/close`, { method: 'POST' });
        const msg = await res.text();
        alert(msg);

        if (res.ok) {
            fetchSuddenMissions(); // 어드민 표 새로고침 (마감시간이 현재로 바뀐 것 확인 가능)
        }
    } catch (e) { console.error(e); }
}