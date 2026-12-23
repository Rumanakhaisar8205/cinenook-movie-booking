'use strict';
const $=s=>document.querySelector(s), app=$('#app');
const state={movies:[],genre:'All movies',query:'',route:'home',movie:null,shows:[],date:null,map:null,selected:new Set(),
    token:sessionStorage.getItem('cinenookToken'),user:null,adminMovies:[],theatres:[],edit:null,busy:false,ticket:null};
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const art=m=>'/assets/'+(['orbit','neon','forest','dunes'].includes(m?.artwork)?m.artwork:'forest')+'.jpg';
const money=v=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(Number(v));
const indiaDate=v=>new Date(v+'+05:30');
const timeFmt=v=>new Intl.DateTimeFormat('en-IN',{timeZone:'Asia/Kolkata',hour:'numeric',minute:'2-digit',hour12:true}).format(indiaDate(v));
const dateFmt=v=>new Intl.DateTimeFormat('en-IN',{timeZone:'Asia/Kolkata',weekday:'short',day:'numeric',month:'short',year:'numeric'}).format(indiaDate(v));
function toast(message,failure=false){
    const el=$('#toast');el.textContent=message;el.hidden=false;el.classList.toggle('failure',failure);clearTimeout(toast.timer);
    toast.timer=setTimeout(()=>el.hidden=true,4800);
}
// Keep same-origin local/legacy deployments; the static CDN frontend uses the real API.
const API_BASE=location.origin==='https://cinenook-live-demo.onrender.com'
    ?'https://cinenook-movie-booking.onrender.com':'';
const sleep=ms=>new Promise(resolve=>setTimeout(resolve,ms));
let lastSuccess=0, warming=null;
function connectionMessage(message){
    const banner=$('#connection-status');banner.textContent=message;banner.hidden=!message;
}
async function timedFetch(path,options={},timeout=45000){
    const controller=new AbortController(),timer=setTimeout(()=>controller.abort(),timeout);
    try{return await fetch(API_BASE+'/api'+path,{...options,credentials:'omit',signal:controller.signal});}
    finally{clearTimeout(timer);}
}
async function ensureBackend(force=false){
    if(!force && Date.now()-lastSuccess<60000)return;
    if(warming)return warming;
    warming=(async()=>{
        const started=Date.now(),deadline=started+240000;
        do{
            const seconds=Math.floor((Date.now()-started)/1000);
            connectionMessage('Connecting to the live Java server…'+(seconds>10?' '+seconds+'s. Free hosting may take a few minutes to wake.':''));
            try{
                const res=await timedFetch('/health',{headers:{Accept:'application/json'},cache:'no-store'},20000);
                const data=await res.json().catch(()=>null);
                if(res.ok && data?.status==='UP'){lastSuccess=Date.now();connectionMessage('');return;}
            }catch{/* The free host may temporarily fail before the app is ready. */}
            if(Date.now()<deadline)await sleep(3000);
        }while(Date.now()<deadline);
        connectionMessage('');
        throw new Error('The live server has not finished starting. Please select Explore to retry.');
    })();
    try{await warming;}finally{warming=null;}
}
async function api(url,options={}){
    await ensureBackend();
    const method=(options.method||'GET').toUpperCase();
    const headers={Accept:'application/json',...(options.body?{'Content-Type':'application/json'}:{}),...(state.token?{Authorization:'Bearer '+state.token}:{}),...options.headers};
    const request={...options,headers,body:options.body?JSON.stringify(options.body):undefined};
    let response,data;
    for(let attempt=0;attempt<2;attempt++){
        try{
            response=await timedFetch(url,request,60000);
            data=response.status===204?null:await response.json().catch(()=>null);
            if([502,503,504].includes(response.status)||(response.ok&&response.status!==204&&data===null))throw new Error('Server is waking up.');
            lastSuccess=Date.now();
            break;
        }catch(e){
            lastSuccess=0;
            // Only retry safe reads. Never automatically replay a booking or other write.
            if(method==='GET'&&attempt===0){await ensureBackend(true);continue;}
            throw new Error(method==='GET'?'Unable to connect to the live server. Please retry.':'Connection interrupted. Check whether the action completed before trying again.');
        }
    }
    if(!response.ok){
        if(response.status===401 && !url.startsWith('/auth/login') && !url.startsWith('/auth/register')){
            state.token=null;state.user=null;sessionStorage.removeItem('cinenookToken');nav();
        }
        const e=new Error(data?.message||'Request failed. Please try again.');e.status=response.status;throw e;
    }
    return data;
}
function nav(){
    $('#auth-button').textContent=state.user?'Sign out':'Sign in';
    $('#nav-admin').classList.toggle('hidden',state.user?.role!=='ADMIN');
    ['home','tickets','admin'].forEach(x=>$('#nav-'+x).classList.toggle('active',state.route===x || (x==='home'&&['shows','seats','success'].includes(state.route))));
}
function route(name){state.route=name;nav();window.scrollTo({top:0,behavior:'instant'});}
function loading(){app.innerHTML='<div class="loading">Loading…</div>';}
function errorView(e){app.innerHTML='<div class="error">'+esc(e.message)+'</div><button class="btn btn-outline-light mt-3" data-action="home">Back to movies</button>';}
const empty=(title,copy,button='')=>'<div class="empty"><h2>'+esc(title)+'</h2><p>'+esc(copy)+'</p>'+button+'</div>';
const back=(label,action)=>'<button class="back" data-action="'+action+'">← '+esc(label)+'</button>';
const meta=m=>esc(m.genre)+' · '+esc(m.language)+' · '+m.duration+' min · '+esc(m.certificate);
function poster(m){return '<img class="mini-poster" src="'+art(m)+'" alt="" loading="lazy">';}
function movieCard(m){return '<article class="movie-card"><div class="poster"><img src="'+art(m)+'" alt="" loading="lazy"><span class="poster-badge">'+esc(m.certificate)+'</span><span class="poster-title">'+esc(m.title)+'</span></div><div class="movie-info"><h3>'+esc(m.title)+'</h3><div class="movie-meta">'+esc(m.genre)+' · '+m.duration+' min · '+esc(m.language)+'</div><button class="btn btn-primary" data-action="movie" data-id="'+m.id+'">Book tickets</button></div></article>';}
function renderMovies(){
    const q=state.query.trim().toLowerCase(), found=state.movies.filter(m=>(state.genre==='All movies'||m.genre===state.genre)&&[m.title,m.genre,m.language].join(' ').toLowerCase().includes(q));
    $('#movie-list').innerHTML=found.length?found.map(movieCard).join(''):empty('No matching movies','Try another title, genre or language.');
    $('#movie-list').classList.toggle('movie-grid',!!found.length);
    $('#movie-count').textContent=found.length+' '+(found.length===1?'movie':'movies')+' showing';
    document.querySelectorAll('.filter').forEach(el=>{el.classList.toggle('active',el.dataset.genre===state.genre);el.setAttribute('aria-pressed',el.dataset.genre===state.genre);});
}
async function home(){
    route('home');loading();
    try{
        state.movies=await api('/movies');state.genre='All movies';state.query='';
        const feature=state.movies[0];
        app.innerHTML=(feature?'<section class="hero"><img class="hero-art" src="'+art(feature)+'" alt=""><div class="hero-content"><span class="eyebrow">Now showing in Hubballi</span><h1>Make it a <span>movie night.</span></h1><p>'+esc(feature.description)+'</p><div class="hero-meta"><strong>'+esc(feature.title)+'</strong><span class="dot"></span><span>'+esc(feature.genre)+'</span><span class="dot"></span><span>'+feature.duration+' min</span><span class="hero-tag">'+esc(feature.certificate)+'</span></div><button class="btn btn-primary btn-lg" data-action="movie" data-id="'+feature.id+'">Find showtimes <span aria-hidden="true">→</span></button></div><span class="hero-art-label">FEATURED FILM</span></section>':'')+
        '<div class="section-head"><div><h2>Now showing</h2><p id="movie-count"></p></div><label class="search"><span class="search-icon" aria-hidden="true">⌕</span><input id="movie-search" type="search" aria-label="Search movies" placeholder="Search movies…"></label></div><div class="filters">'+['All movies',...new Set(state.movies.map(m=>m.genre))].map(g=>'<button class="filter" data-action="filter" data-genre="'+esc(g)+'">'+esc(g)+'</button>').join('')+'</div><div id="movie-list" class="movie-grid"></div>';
        renderMovies();
        $('#movie-search').addEventListener('input',e=>{state.query=e.target.value;renderMovies();});
    }catch(e){errorView(e);}
}
function banner(m){return '<section class="movie-banner">'+poster(m)+'<div><h1>'+esc(m.title)+'</h1><div class="muted small">'+meta(m)+'</div><p>'+esc(m.description)+'</p></div></section>';}
async function showtimes(movieId){
    route('shows');loading();
    try{
        state.movie=state.movies.find(m=>m.id===movieId)|| (await api('/movies')).find(m=>m.id===movieId);
        if(!state.movie)throw new Error('Movie not found.');
        state.shows=await api('/movies/'+movieId+'/shows');state.date=state.shows[0]?.startsAt.slice(0,10);
        renderShows();
    }catch(e){errorView(e);}
}
function renderShows(){
    const dates=[...new Set(state.shows.map(s=>s.startsAt.slice(0,10)))];
    const list=state.shows.filter(s=>s.startsAt.startsWith(state.date||'—'));
    const grouped=[...new Set(list.map(s=>s.theatre.id))].map(id=>({theatre:list.find(s=>s.theatre.id===id).theatre,shows:list.filter(s=>s.theatre.id===id)}));
    const dateButtons=dates.map(d=>{
        const dt=indiaDate(d+'T12:00:00'),weekday=new Intl.DateTimeFormat('en-IN',{timeZone:'Asia/Kolkata',weekday:'short'}).format(dt),month=new Intl.DateTimeFormat('en-IN',{timeZone:'Asia/Kolkata',month:'short'}).format(dt);
        return '<button class="date-btn '+(d===state.date?'active':'')+'" data-action="date" data-date="'+d+'" aria-pressed="'+(d===state.date)+'"><span class="tiny">'+weekday+'</span><strong>'+d.slice(8,10)+'</strong><span class="tiny">'+month+'</span></button>';
    }).join('');
    const venues=grouped.map(g=>'<section class="venue"><h3>'+esc(g.theatre.name)+'</h3><span class="muted small">'+esc(g.theatre.location)+'</span><div class="show-times">'+g.shows.map(s=>'<button class="time-btn" data-action="show" data-id="'+s.id+'" '+(s.available===0?'disabled':'')+'><span>'+timeFmt(s.startsAt)+'</span><small>'+esc(s.screen)+' · '+s.available+' free</small><small>from '+money(s.basePrice)+'</small></button>').join('')+'</div></section>').join('');
    app.innerHTML=back('All movies','home')+'<div class="breadcrumb-line"><strong>1. Showtime</strong> &nbsp;›&nbsp; 2. Seats &nbsp;›&nbsp; 3. Ticket</div>'+banner(state.movie)+'<div class="show-layout"><section class="panel"><h2>Select a date</h2><div class="date-strip">'+dateButtons+'</div><h2>Available showtimes</h2>'+(venues||empty('No upcoming shows','Please choose another movie.'))+'</section><aside class="panel"><h2>Film details</h2><div class="detail-row"><span>Language</span><strong>'+esc(state.movie.language)+'</strong></div><div class="detail-row"><span>Genre</span><strong>'+esc(state.movie.genre)+'</strong></div><div class="detail-row"><span>Duration</span><strong>'+state.movie.duration+' min</strong></div><div class="detail-row"><span>Certificate</span><strong>'+esc(state.movie.certificate)+'</strong></div><p class="muted small mt-3 mb-0">All session times are shown in Indian Standard Time (IST).</p></aside></div>';
}
async function openSeats(id){
    route('seats');loading();
    try{state.map=await api('/shows/'+id+'/seats');state.movie=state.map.show.movie;state.selected=new Set();renderSeats();}
    catch(e){errorView(e);}
}
function selectedSeats(){return state.map?.seats.filter(s=>state.selected.has(s.id))||[];}
function total(){return selectedSeats().reduce((sum,s)=>sum+Number(s.price),0);}
function renderSeats(){
    const show=state.map.show,seats=state.map.seats,rows=[...new Set(seats.map(s=>s.number[0]))];
    const rowsHtml=rows.map((r,i)=>{
        const rowSeats=seats.filter(s=>s.number.startsWith(r));
        const buttons=rowSeats.map((s,j)=>(j===6?'<span aria-hidden="true"></span>':'')+'<button data-action="seat" data-id="'+s.id+'" data-seat="'+esc(s.number)+'" class="seat '+(s.category==='PREMIUM'?'premium ':'')+(s.status==='BOOKED'?'booked':'')+'" '+(s.status==='BOOKED'?'disabled':'')+' aria-label="'+esc(s.number+', '+s.category.toLowerCase()+', '+money(s.price)+', '+s.status.toLowerCase())+'" aria-pressed="false" title="'+esc(s.number+' · '+money(s.price))+'">'+esc(s.number.slice(1))+'</button>').join('');
        return (i===0||r==='F'?'<div class="section-label">'+(r==='F'?'Premium · '+money(rowSeats[0].price):'Standard · '+money(rowSeats[0].price))+'</div>':'')+'<div class="seat-row"><span class="seat-row-label">'+r+'</span>'+buttons+'<span class="seat-row-label">'+r+'</span></div>';
    }).join('');
    app.innerHTML=back('Back to showtimes','showtimes')+'<div class="breadcrumb-line">1. Showtime &nbsp;›&nbsp; <strong>2. Seats</strong> &nbsp;›&nbsp; 3. Ticket</div><div class="section-head mt-1"><div><h1 class="page-title">Choose your seats</h1><p>'+esc(show.movie.title)+' · '+esc(show.theatre.name)+' · '+dateFmt(show.startsAt)+' · '+timeFmt(show.startsAt)+'</p></div></div><div class="seat-layout"><section class="panel seat-panel"><div class="seat-panel-head"><h2>'+esc(show.screen)+'</h2><span class="muted small">'+show.available+' available · max 8 tickets</span></div><div class="screen">SCREEN</div><div class="seat-scroll"><div class="seat-grid">'+rowsHtml+'</div></div><div class="legend"><span class="legend-item"><i class="legend-swatch"></i>Available</span><span class="legend-item"><i class="legend-swatch sel"></i>Selected</span><span class="legend-item"><i class="legend-swatch book"></i>Booked</span><span class="legend-item"><i class="legend-swatch prem"></i>Premium</span></div></section><aside class="panel summary"><h2>Booking summary</h2><div class="summary-movie">'+poster(show.movie)+'<div><h3>'+esc(show.movie.title)+'</h3><div class="muted tiny">'+esc(show.movie.language)+' · '+esc(show.movie.certificate)+'</div></div></div><div class="detail-row"><span>Venue</span><strong>'+esc(show.theatre.name)+'<br>'+esc(show.screen)+'</strong></div><div class="detail-row"><span>Showtime</span><strong>'+dateFmt(show.startsAt)+'<br>'+timeFmt(show.startsAt)+'</strong></div><div class="small mt-3 strong">Your seats</div><div class="seat-pills" id="seat-pills"></div><div class="detail-row"><span id="ticket-count">Tickets</span><strong id="ticket-price">'+money(0)+'</strong></div><div class="detail-row"><span>Booking fee</span><strong>'+money(0)+'</strong></div><div class="price-total"><span>Total</span><strong id="total-price">'+money(0)+'</strong></div><button id="checkout" class="btn btn-primary" data-action="checkout" disabled>Continue</button><p class="tiny muted text-center mt-3 mb-0">Seats are confirmed only after booking. Demo payment only.</p></aside></div>';
    updateSeatSummary();
}
function updateSeatSummary(){
    const selected=selectedSeats();
    document.querySelectorAll('.seat[data-id]').forEach(btn=>{
        const on=state.selected.has(Number(btn.dataset.id));btn.classList.toggle('selected',on);btn.setAttribute('aria-pressed',String(on));
    });
    $('#seat-pills').innerHTML=selected.length?selected.map(s=>'<span class="seat-pill">'+esc(s.number)+'</span>').join(''):'<span class="muted tiny">No seats selected yet</span>';
    $('#ticket-count').textContent=selected.length+' '+(selected.length===1?'ticket':'tickets');
    $('#ticket-price').textContent=money(total());$('#total-price').textContent=money(total());
    $('#checkout').disabled=!selected.length;
    $('#checkout').textContent=state.user?'Continue to payment':'Sign in & continue';
}
function toggleSeat(id){
    if(state.selected.has(id))state.selected.delete(id);
    else if(state.selected.size>=8){toast('You can choose up to 8 seats.',true);return;}
    else state.selected.add(id);
    updateSeatSummary();
}
function authDialog(register=false){
    const dialog=$('#auth-dialog'), mode=register?'register':'login';
    $('#auth-view').innerHTML='<div class="dialog-head"><h2 id="auth-title">'+(register?'Create your account':'Welcome back')+'</h2><button class="close-btn" type="button" data-action="close-auth" aria-label="Close">×</button></div><p class="small muted">'+(register?'Book your next movie in just a few clicks.':'Sign in to book tickets and view your bookings.')+'</p><form id="auth-form" data-mode="'+mode+'">'+(register?'<label class="form-label" for="auth-name">Full name</label><input class="form-control mb-3" id="auth-name" name="name" maxlength="80" autocomplete="name" required>':'')+'<label class="form-label" for="auth-email">Email</label><input class="form-control mb-3" id="auth-email" name="email" type="email" maxlength="160" autocomplete="email" required><label class="form-label" for="auth-password">Password</label><input class="form-control mb-2" id="auth-password" name="password" type="password" '+(register?'minlength="8" autocomplete="new-password"':'autocomplete="current-password"')+' maxlength="72" required>'+ (register?'<p class="form-text">At least 8 characters.</p>':'')+'<p class="admin-form-message" id="auth-error" role="alert"></p><button class="btn btn-primary w-100" type="submit">'+(register?'Create account':'Sign in')+'</button></form><p class="small muted text-center mt-3 mb-0">'+(register?'Already have an account? <button class="text-btn" data-action="login-mode">Sign in</button>':'New to CineNook? <button class="text-btn" data-action="register-mode">Create account</button>')+'</p>';
    if(!dialog.open)dialog.showModal();
    $('#auth-form').addEventListener('submit',async e=>{
        e.preventDefault();const btn=e.target.querySelector('button[type=submit]');btn.disabled=true;
        try{
            const result=await api('/auth/'+mode,{method:'POST',body:Object.fromEntries(new FormData(e.target))});
            state.token=result.token;state.user=result.user;sessionStorage.setItem('cinenookToken',state.token);
            dialog.close();nav();toast('Welcome, '+state.user.name+'!');
            if(state.route==='seats')updateSeatSummary();
        }catch(err){$('#auth-error').textContent=err.message;btn.disabled=false;}
    });
}
async function signOut(){
    try{await api('/auth/logout',{method:'POST'});}catch{}
    sessionStorage.removeItem('cinenookToken');state.token=null;state.user=null;nav();toast('Signed out.');
    if(state.route==='tickets'||state.route==='admin')await home();else if(state.route==='seats')updateSeatSummary();
}
function checkout(){
    if(!state.user){authDialog();return;}
    if(!state.selected.size)return;
    $('#payment-view').innerHTML='<div class="dialog-head"><h2 id="payment-title">Confirm your booking</h2><button class="close-btn" data-action="close-payment" aria-label="Close">×</button></div><p class="muted small">This is a simulated payment. No card details are required and no money is charged.</p><div class="detail-row"><span>Seats</span><strong>'+selectedSeats().map(s=>esc(s.number)).join(', ')+'</strong></div><div class="price-total"><span>Total</span><strong>'+money(total())+'</strong></div><p class="admin-form-message" id="payment-error" role="alert"></p><button class="btn btn-primary w-100" id="pay-button" data-action="pay">Confirm demo payment</button>';
    $('#payment-dialog').showModal();
}
async function pay(){
    if(state.busy)return;state.busy=true;$('#pay-button').disabled=true;$('#pay-button').textContent='Confirming…';
    try{
        state.ticket=await api('/bookings',{method:'POST',body:{showId:state.map.show.id,seatIds:[...state.selected],paymentMethod:'DEMO'}});
        $('#payment-dialog').close();state.selected.clear();renderSuccess();
    }catch(e){
        if(e.status===409){$('#payment-dialog').close();toast(e.message,true);await openSeats(state.map.show.id);}
        else{$('#payment-error').textContent=e.message;$('#pay-button').disabled=false;$('#pay-button').textContent='Confirm demo payment';}
    }finally{state.busy=false;}
}
function ticketCard(t,actions=true){
    const canCancel=t.status==='CONFIRMED'&&indiaDate(t.startsAt)>new Date();
    return '<article class="ticket-card"><div class="ticket-top">'+poster(t.movie)+'<div><span class="status-pill '+(t.status==='CANCELLED'?'cancelled':'')+'">'+esc(t.status)+'</span><h2>'+esc(t.movie.title)+'</h2><div class="small">'+esc(t.theatre.name)+' · '+esc(t.screen)+'</div><div class="muted small">'+dateFmt(t.startsAt)+' · '+timeFmt(t.startsAt)+'</div><div class="small mt-1">Seats: <strong>'+t.seats.map(esc).join(', ')+'</strong></div></div></div><div class="ticket-bottom"><div><span class="tiny muted">Booking reference</span><div class="ticket-ref">'+esc(t.reference)+'</div><div class="tiny muted mt-1">Demo payment: '+esc(t.paymentStatus)+'</div></div><div><div class="ticket-total">'+money(t.total)+'</div>'+(actions&&canCancel?'<button class="btn btn-danger-outline btn-sm no-print" data-action="cancel-ticket" data-ref="'+esc(t.reference)+'">Cancel ticket</button>':'')+'</div></div></article>';
}
function renderSuccess(){
    route('success');app.innerHTML='<section class="ticket-success"><div class="success-icon" aria-hidden="true">✓</div><h1>Booking confirmed!</h1><p class="muted">You are all set for movie night. Keep your ticket handy.</p>'+ticketCard(state.ticket,false)+'<div class="d-flex justify-content-center gap-2 no-print"><button class="btn btn-outline-light" data-action="print">Print ticket</button><button class="btn btn-primary" data-action="tickets">My tickets</button></div></section>';
}
async function tickets(){
    if(!state.user){authDialog();return;}
    route('tickets');loading();
    try{
        let data=await api('/bookings');app.innerHTML='<div class="section-head mt-0"><div><h1 class="page-title">My tickets</h1><p>Manage your confirmed and cancelled bookings.</p></div><button class="btn btn-primary" data-action="home">Explore movies</button></div>'+(data.length?'<div class="ticket-grid">'+data.map(t=>ticketCard(t)).join('')+'</div>':empty('No bookings yet','Choose a movie and reserve your first seat.','<button class="btn btn-primary" data-action="home">Explore movies</button>'));
    }catch(e){errorView(e);}
}
let confirmHandler=null;
function confirm(title,description,button,onConfirm){
    confirmHandler=onConfirm;$('#confirm-view').innerHTML='<div class="dialog-head"><h2 id="confirm-title">'+esc(title)+'</h2><button class="close-btn" data-action="close-confirm" aria-label="Close">×</button></div><p class="muted small">'+esc(description)+'</p><p id="confirm-error" class="admin-form-message" role="alert"></p><button id="confirm-button" class="btn btn-danger-outline w-100" data-action="run-confirm">'+esc(button)+'</button>';
    $('#confirm-dialog').showModal();
}
function cancelTicket(ref){
    confirm('Cancel this booking?','All seats will be released and the simulated payment marked refunded.','Cancel booking',async()=>{await api('/bookings/'+ref+'/cancel',{method:'POST'});toast('Booking cancelled. Seats released.');await tickets();});
}
const option=(value,label)=>'<option value="'+esc(value)+'">'+esc(label)+'</option>';
function adminMovieForm(){
    const m=state.edit||{title:'',genre:'',duration:120,language:'English',certificate:'U/A',description:'',artwork:'default'};
    return '<section class="panel"><h2>'+(state.edit?'Edit movie':'Add a movie')+'</h2><form id="movie-form"><div class="row g-3"><div class="col-12"><label class="form-label" for="m-title">Title</label><input class="form-control" id="m-title" name="title" required maxlength="100" value="'+esc(m.title)+'"></div><div class="col-6"><label class="form-label" for="m-genre">Genre</label><input class="form-control" id="m-genre" name="genre" maxlength="50" required value="'+esc(m.genre)+'"></div><div class="col-6"><label class="form-label" for="m-duration">Duration (min)</label><input class="form-control" id="m-duration" name="duration" type="number" min="1" max="500" required value="'+m.duration+'"></div><div class="col-6"><label class="form-label" for="m-lang">Language</label><input class="form-control" id="m-lang" name="language" maxlength="40" required value="'+esc(m.language)+'"></div><div class="col-6"><label class="form-label" for="m-cert">Certificate</label><input class="form-control" id="m-cert" name="certificate" maxlength="10" required value="'+esc(m.certificate)+'"></div><div class="col-12"><label class="form-label" for="m-art">Poster artwork</label><select class="form-select" id="m-art" name="artwork">'+['orbit','neon','forest','dunes','default'].map(a=>'<option value="'+a+'" '+(m.artwork===a?'selected':'')+'>'+a+'</option>').join('')+'</select></div><div class="col-12"><label class="form-label" for="m-desc">Description</label><textarea class="form-control" id="m-desc" name="description" maxlength="700" rows="3" required>'+esc(m.description)+'</textarea></div></div><p class="admin-form-message mt-2" id="movie-error" role="alert"></p><button class="btn btn-primary" type="submit">'+(state.edit?'Save changes':'Add movie')+'</button> '+(state.edit?'<button type="button" class="btn btn-outline-light" data-action="clear-edit">Cancel edit</button>':'')+'</form></section>';
}
function adminShowForm(){
    return '<section class="panel"><h2>Schedule a show</h2><form id="show-form"><div class="row g-3"><div class="col-12"><label class="form-label" for="s-movie">Movie</label><select class="form-select" id="s-movie" name="movieId" required>'+state.adminMovies.filter(m=>m.active).map(m=>option(m.id,m.title)).join('')+'</select></div><div class="col-12"><label class="form-label" for="s-theatre">Theatre</label><select class="form-select" id="s-theatre" name="theatreId" required>'+state.theatres.map(t=>option(t.id,t.name)).join('')+'</select></div><div class="col-12"><label class="form-label" for="s-screen">Screen</label><input class="form-control" name="screen" id="s-screen" required maxlength="40" placeholder="Screen 5"></div><div class="col-12"><label class="form-label" for="s-date">Starts at (IST)</label><input class="form-control" type="datetime-local" name="startsAt" id="s-date" required></div><div class="col-12"><label class="form-label" for="s-price">Standard ticket price (₹)</label><input class="form-control" name="basePrice" id="s-price" type="number" step=".01" min="1" max="10000" required value="200"><div class="form-text">Premium seats are ₹80 more. A layout of 84 seats is automatically created.</div></div></div><p class="admin-form-message mt-2" id="show-error" role="alert"></p><button class="btn btn-primary" type="submit">Schedule show</button></form></section>';
}
function renderAdmin(){
    app.innerHTML='<div class="section-head mt-0"><div><h1 class="page-title">Cinema management</h1><p>Manage the catalogue and schedule screenings.</p></div></div><div class="admin-grid">'+adminMovieForm()+adminShowForm()+'</div><section class="panel admin-movies"><h2>Movie catalogue</h2>'+state.adminMovies.map(m=>'<div class="admin-row"><div class="admin-row-title"><img src="'+art(m)+'" alt=""><div><strong>'+esc(m.title)+'</strong><div class="muted tiny">'+esc(m.genre)+' · '+(m.active?'Active':'Archived')+'</div></div></div><div class="actions"><button class="btn btn-outline-light btn-sm" data-action="edit-movie" data-id="'+m.id+'">Edit</button>'+(m.active?'<button class="btn btn-danger-outline btn-sm" data-action="archive" data-id="'+m.id+'">Archive</button>':'')+'</div></div>').join('')+'</section>';
    $('#movie-form').addEventListener('submit',async e=>{
        e.preventDefault();const data=Object.fromEntries(new FormData(e.target));data.duration=Number(data.duration);const btn=e.target.querySelector('[type=submit]');btn.disabled=true;
        try{await api('/admin/movies'+(state.edit?'/'+state.edit.id:''),{method:state.edit?'PUT':'POST',body:data});toast('Movie saved.');state.edit=null;await admin();}
        catch(err){$('#movie-error').textContent=err.message;btn.disabled=false;}
    });
    $('#show-form').addEventListener('submit',async e=>{
        e.preventDefault();const data=Object.fromEntries(new FormData(e.target));data.movieId=Number(data.movieId);data.theatreId=Number(data.theatreId);data.basePrice=Number(data.basePrice);const btn=e.target.querySelector('[type=submit]');btn.disabled=true;
        try{await api('/admin/shows',{method:'POST',body:data});toast('Show scheduled with 84 seats.');e.target.reset();btn.disabled=false;}
        catch(err){$('#show-error').textContent=err.message;btn.disabled=false;}
    });
}
async function admin(){
    if(state.user?.role!=='ADMIN'){toast('Admin access required.',true);return;}
    route('admin');loading();
    try{[state.adminMovies,state.theatres]=await Promise.all([api('/admin/movies'),api('/theatres')]);renderAdmin();}
    catch(e){errorView(e);}
}
document.addEventListener('click',async e=>{
    const el=e.target.closest('[data-action]');if(!el||el.disabled)return;
    const id=Number(el.dataset.id);
    switch(el.dataset.action){
        case 'home': await home();break;
        case 'tickets':await tickets();break;
        case 'admin':state.edit=null;await admin();break;
        case 'auth':state.user?await signOut():authDialog();break;
        case 'close-auth':$('#auth-dialog').close();break;
        case 'register-mode':authDialog(true);break;
        case 'login-mode':authDialog();break;
        case 'filter':state.genre=el.dataset.genre;renderMovies();break;
        case 'movie':await showtimes(id);break;
        case 'showtimes':await showtimes(state.movie.id);break;
        case 'date':state.date=el.dataset.date;renderShows();break;
        case 'show':await openSeats(id);break;
        case 'seat':toggleSeat(id);break;
        case 'checkout':checkout();break;
        case 'close-payment':if(!state.busy)$('#payment-dialog').close();break;
        case 'pay':await pay();break;
        case 'print':window.print();break;
        case 'cancel-ticket':cancelTicket(el.dataset.ref);break;
        case 'close-confirm':$('#confirm-dialog').close();break;
        case 'run-confirm':
            el.disabled=true;try{await confirmHandler();$('#confirm-dialog').close();}catch(err){$('#confirm-error').textContent=err.message;el.disabled=false;}break;
        case 'edit-movie':state.edit=state.adminMovies.find(m=>m.id===id);renderAdmin();window.scrollTo({top:0,behavior:'smooth'});break;
        case 'clear-edit':state.edit=null;renderAdmin();break;
        case 'archive':confirm('Archive movie?','It will no longer be shown to customers. Existing tickets remain in booking history.','Archive movie',async()=>{await api('/admin/movies/'+id,{method:'DELETE'});state.edit=null;toast('Movie archived.');await admin();});break;
    }
});
$('#payment-dialog').addEventListener('cancel',e=>{if(state.busy)e.preventDefault();});
(async function init(){
    loading();
    try{await ensureBackend();}catch(e){errorView(e);return;}
    if(state.token){try{state.user=await api('/auth/me');}catch(e){if(e.status===401){state.token=null;sessionStorage.removeItem('cinenookToken');}}}
    await home();
})();
