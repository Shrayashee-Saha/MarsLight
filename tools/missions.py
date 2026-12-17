import heapq, itertools, collections, math
INF=float('inf')

# ---------- M1 Great Collapse: MST (Kruskal) of habitat power links ----------
HAB=['Hab-A','Hab-B','Hab-C','Hab-D','Hab-E','Hab-F']
LINKS=[('Hab-A','Hab-B',4),('Hab-A','Hab-C',2),('Hab-B','Hab-C',5),('Hab-B','Hab-D',10),
       ('Hab-C','Hab-D',3),('Hab-C','Hab-E',8),('Hab-D','Hab-E',6),('Hab-D','Hab-F',7),('Hab-E','Hab-F',1)]
def kruskal(nodes,links):
    parent={v:v for v in nodes}
    def find(x):
        while parent[x]!=x: parent[x]=parent[parent[x]]; x=parent[x]
        return x
    chosen=[]; total=0
    for u,v,w in sorted(links,key=lambda e:e[2]):
        ru,rv=find(u),find(v)
        if ru!=rv: parent[ru]=rv; chosen.append((u,v,w)); total+=w
    return total,chosen

# ---------- M2 Lost Rover: Dijkstra on terrain (cost = effort), danger tiles cost 9 ----------
TERRAIN={('Base','Dune'):2,('Base','Ridge'):4,('Dune','Crater'):3,('Dune','Canyon'):9,
         ('Ridge','Crater'):1,('Crater','Rover'):2,('Canyon','Rover'):1,('Ridge','Rover'):7}
def graph_undirected(edges):
    g=collections.defaultdict(list)
    for (u,v),w in edges.items(): g[u].append((v,w)); g[v].append((u,w))
    return g
def dijkstra(g,s):
    d={v:INF for v in g}; d[s]=0; prev={}; pq=[(0,s)]
    while pq:
        du,u=heapq.heappop(pq)
        if du>d[u]: continue
        for v,w in g[u]:
            if du+w<d[v]: d[v]=du+w; prev[v]=u; heapq.heappush(pq,(d[v],v))
    return d,prev
def path_to(prev,s,t):
    p=[t]
    while p[-1]!=s: p.append(prev[p[-1]])
    return p[::-1]

# ---------- M3 Oxygen Crisis: max flow (Edmonds-Karp) ----------
PIPES=[('Plant','P1',16),('Plant','P2',13),('P1','P3',12),('P2','P1',4),('P2','P4',14),
       ('P3','P2',9),('P3','Hab',20),('P4','P3',7),('P4','Hab',4)]
def edmonds_karp(edges,s,t):
    cap=collections.defaultdict(lambda: collections.defaultdict(int))
    for u,v,c in edges: cap[u][v]+=c
    flow=0; paths=[]
    while True:
        par={s:None}; q=collections.deque([s])
        while q and t not in par:
            u=q.popleft()
            for v in list(cap[u]):
                if v not in par and cap[u][v]>0: par[v]=u; q.append(v)
        if t not in par: break
        p=[]; v=t
        while par[v] is not None: p.append((par[v],v)); v=par[v]
        p=p[::-1]; f=min(cap[u][v] for u,v in p)
        for u,v in p: cap[u][v]-=f; cap[v][u]+=f
        flow+=f; paths.append(([p[0][0]]+[v for _,v in p],f))
    reach={s}; q=collections.deque([s])
    while q:
        u=q.popleft()
        for v in cap[u]:
            if v not in reach and cap[u][v]>0: reach.add(v); q.append(v)
    return flow,paths,reach

# ---------- M4 Rescue team: bipartite matching astronauts -> missions ----------
SKILLS={'Ana':['Medic','Drone'],'Bo':['Drone'],'Chen':['Rover'],'Dev':['Rover','Medic']}
MISSIONS=['Rescue-Rover','Medic-Dome','Drone-Survey','Repair-Solar']
MSKILL={'Rescue-Rover':['Rover'],'Medic-Dome':['Medic'],'Drone-Survey':['Drone'],'Repair-Solar':['Rover','Drone']}
def bipartite(adj):
    match={}
    def aug(a,seen):
        for m in adj[a]:
            if m in seen: continue
            seen.add(m)
            if m not in match or aug(match[m],seen): match[m]=a; return True
        return False
    size=sum(aug(a,set()) for a in adj)
    return size,{v:k for k,v in match.items()}
ADJ={a:[m for m in MISSIONS if any(s in SKILLS[a] for s in MSKILL[m])] for a in SKILLS}

# ---------- M5 Build the Future: topological order of construction ----------
BUILD={'Power':[],'Water':['Power'],'Greenhouse':['Water'],'Dome':['Power'],'Lab':['Dome','Water'],'Oxygen':['Power','Water'],'Hospital':['Dome','Oxygen']}
def topo(deps):
    indeg={v:0 for v in deps}
    for v in deps:
        for u in deps[v]: indeg[v]+=1
    q=sorted(v for v in deps if indeg[v]==0); order=[]
    succ=collections.defaultdict(list)
    for v in deps:
        for u in deps[v]: succ[u].append(v)
    while q:
        u=q.pop(0); order.append(u)
        for v in sorted(succ[u]):
            indeg[v]-=1
            if indeg[v]==0: q.append(v); q.sort()
    return order if len(order)==len(deps) else None

# ---------- M6 Broken network: SCC (Kosaraju) ----------
NET={'Dome':['Relay'],'Relay':['Dome','Radar'],'Radar':['Tower'],'Tower':['Radar','Antenna'],'Antenna':['Sat'],'Sat':['Antenna']}
def scc(g):
    seen=set(); order=[]
    def d1(u):
        seen.add(u)
        for v in g[u]:
            if v not in seen: d1(v)
        order.append(u)
    for u in g:
        if u not in seen: d1(u)
    rg=collections.defaultdict(list)
    for u in g:
        for v in g[u]: rg[v].append(u)
    seen2=set(); comps=[]
    def d2(u,c):
        seen2.add(u); c.append(u)
        for v in rg[u]:
            if v not in seen2: d2(v,c)
    for u in reversed(order):
        if u not in seen2: c=[]; d2(u,c); comps.append(sorted(c))
    return comps

# ---------- M7 Resource market: max subarray and best buy/sell ----------
PRICES=[7,1,5,3,6,4]
def best_trade(p):
    lo=p[0]; best=0; bd=(0,0)
    for j in range(1,len(p)):
        if p[j]-lo>best: best=p[j]-lo; bd=(p.index(lo),j)
        lo=min(lo,p[j])
    return best
DAILY=[-2,1,-3,4,-1,2,1,-5,4]
def max_subarray(a):
    best=cur=a[0]
    for x in a[1:]: cur=max(x,cur+x); best=max(best,cur)
    return best

# ---------- M8 Mission calendar: activity selection ----------
MISSIONS_CAL=[('Survey',1,4),('Core',3,5),('Dust',0,6),('Solar',5,7),('Dig',3,8),('Lab',5,9),('Ice',6,10),('Radio',8,11),('Relay',8,12),('Drill',2,13),('Return',12,14)]
def activity(acts):
    chosen=[]; last=-1
    for n,s,f in sorted(acts,key=lambda a:a[2]):
        if s>=last: chosen.append(n); last=f
    return chosen

# ---------- M9 Signal lost: N-Queens (antennas) ----------
def queens(N):
    sols=[]
    def ok(x,k,r): return all(x[i]!=r and abs(x[i]-r)!=abs(i-k) for i in range(k))
    def rec(x):
        if len(x)==N: sols.append(tuple(x)); return
        for r in range(1,N+1):
            if ok(x,len(x),r): rec(x+[r])
    rec([]); return sols

# ---------- M10 Last transmission: Huffman ----------
def huffman_bits(text):
    freq=collections.Counter(text)
    h=[(f,i,s) for i,(s,f) in enumerate(freq.items())]; heapq.heapify(h); c=len(h)
    while len(h)>1:
        a=heapq.heappop(h); b=heapq.heappop(h); c+=1; heapq.heappush(h,(a[0]+b[0],c,(a,b)))
    codes={}
    def walk(n,code):
        if isinstance(n[2],tuple): walk(n[2][0],code+'0'); walk(n[2][1],code+'1')
        else: codes[n[2]]=code or '0'
    walk(h[0],'')
    return sum(freq[s]*len(codes[s]) for s in freq), codes

if __name__=="__main__":
    print("M1 MST cost",kruskal(HAB,LINKS))
    g=graph_undirected(TERRAIN); d,prev=dijkstra(g,'Base'); print("M2 rover",d['Rover'],path_to(prev,'Base','Rover'))
    f,paths,reach=edmonds_karp(PIPES,'Plant','Hab'); print("M3 oxygen",f,paths,sorted(reach))
    print("M4 matching",bipartite(ADJ))
    print("M5 build",topo(BUILD))
    print("M6 scc",scc(NET))
    print("M7 best trade",best_trade(PRICES),"max subarray",max_subarray(DAILY))
    print("M8 calendar",activity(MISSIONS_CAL))
    print("M9 queens N=6",len(queens(6)),"N=8",len(queens(8)),queens(6)[0])
    print("M10 huffman",huffman_bits("MARS LAST LIGHT SIGNAL CHECK")[0])
