// ════════════════════════════════════════
//  THREE.JS ANIMATED BACKGROUND
// ════════════════════════════════════════

(function () {
  const canvas = document.getElementById('bg-canvas');
  if (!canvas || typeof THREE === 'undefined') return;

  const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.setSize(window.innerWidth, window.innerHeight);
  renderer.setClearColor(0x000000, 0);

  const scene  = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(60, window.innerWidth / window.innerHeight, 0.1, 200);
  camera.position.z = 30;

  // ── FLOATING PARTICLES ──────────────────────
  const particleCount = 180;
  const positions     = new Float32Array(particleCount * 3);
  const particleSizes = new Float32Array(particleCount);
  const colors        = new Float32Array(particleCount * 3);

  const palette = [
    new THREE.Color(0x7c3aed),
    new THREE.Color(0x0ea5e9),
    new THREE.Color(0x10b981),
    new THREE.Color(0xa78bfa),
    new THREE.Color(0x06b6d4),
  ];

  for (let i = 0; i < particleCount; i++) {
    positions[i * 3]     = (Math.random() - 0.5) * 90;
    positions[i * 3 + 1] = (Math.random() - 0.5) * 60;
    positions[i * 3 + 2] = (Math.random() - 0.5) * 40 - 5;
    particleSizes[i] = Math.random() * 2.5 + 0.5;

    const c = palette[Math.floor(Math.random() * palette.length)];
    colors[i * 3]     = c.r;
    colors[i * 3 + 1] = c.g;
    colors[i * 3 + 2] = c.b;
  }

  const particleGeo = new THREE.BufferGeometry();
  particleGeo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
  particleGeo.setAttribute('color',    new THREE.BufferAttribute(colors, 3));
  particleGeo.setAttribute('size',     new THREE.BufferAttribute(particleSizes, 1));

  const particleMat = new THREE.PointsMaterial({
    size: 0.35,
    vertexColors: true,
    transparent: true,
    opacity: 0.65,
    sizeAttenuation: true,
  });

  const particles = new THREE.Points(particleGeo, particleMat);
  scene.add(particles);

  // ── FLOATING GEOMETRIC SHAPES ──────────────────
  const meshes = [];

  function makeMesh(geometry, color, x, y, z) {
    const mat  = new THREE.MeshBasicMaterial({
      color,
      wireframe: true,
      transparent: true,
      opacity: 0.12,
    });
    const mesh = new THREE.Mesh(geometry, mat);
    mesh.position.set(x, y, z);
    mesh.userData = {
      rotSpeedX: (Math.random() - 0.5) * 0.006,
      rotSpeedY: (Math.random() - 0.5) * 0.008,
      rotSpeedZ: (Math.random() - 0.5) * 0.005,
      floatSpeed: Math.random() * 0.004 + 0.001,
      floatAmp:   Math.random() * 1.5 + 0.5,
      baseY: y,
      phase: Math.random() * Math.PI * 2,
    };
    scene.add(mesh);
    meshes.push(mesh);
    return mesh;
  }

  // Icosahedrons
  makeMesh(new THREE.IcosahedronGeometry(4, 1),   0x7c3aed, -22, 8,  -10);
  makeMesh(new THREE.IcosahedronGeometry(2.5, 1), 0x0ea5e9,  18, -5, -8);
  makeMesh(new THREE.IcosahedronGeometry(3, 1),   0x10b981, -5, -10, -12);

  // Octahedrons
  makeMesh(new THREE.OctahedronGeometry(3),  0xa78bfa, 25, 10, -15);
  makeMesh(new THREE.OctahedronGeometry(2),  0x06b6d4, -30, -8, -10);
  makeMesh(new THREE.OctahedronGeometry(1.5),0xf59e0b,  5,  12, -6);

  // Torus
  makeMesh(new THREE.TorusGeometry(4, 0.5, 8, 20), 0x7c3aed, -14, 6, -14);
  makeMesh(new THREE.TorusGeometry(2.5, 0.4, 6, 14), 0x0ea5e9, 20, -10, -10);

  // Small boxes
  makeMesh(new THREE.BoxGeometry(3, 3, 3), 0xa78bfa, 10, 5, -8);
  makeMesh(new THREE.BoxGeometry(2, 2, 2), 0x10b981, -8, -7, -6);

  // ── GRID PLANE ──────────────────────────────
  const gridHelper = new THREE.GridHelper(120, 25, 0x7c3aed, 0x0d0e1f);
  gridHelper.position.y = -20;
  gridHelper.material.opacity = 0.25;
  gridHelper.material.transparent = true;
  scene.add(gridHelper);

  // ── CONNECTING LINES (graph edges between nearby particles) ──
  const linePositions = [];
  const lineColors    = [];
  const maxDist = 12;

  for (let i = 0; i < particleCount; i++) {
    for (let j = i + 1; j < particleCount; j++) {
      const dx = positions[i*3]   - positions[j*3];
      const dy = positions[i*3+1] - positions[j*3+1];
      const dz = positions[i*3+2] - positions[j*3+2];
      const d  = Math.sqrt(dx*dx + dy*dy + dz*dz);
      if (d < maxDist) {
        linePositions.push(
          positions[i*3], positions[i*3+1], positions[i*3+2],
          positions[j*3], positions[j*3+1], positions[j*3+2]
        );
        const alpha = 1 - d / maxDist;
        lineColors.push(0.3*alpha, 0.15*alpha, 0.8*alpha);
        lineColors.push(0.05*alpha, 0.4*alpha, 0.7*alpha);
      }
    }
  }

  const lineGeo = new THREE.BufferGeometry();
  lineGeo.setAttribute('position', new THREE.Float32BufferAttribute(linePositions, 3));
  lineGeo.setAttribute('color',    new THREE.Float32BufferAttribute(lineColors,    3));

  const lineMat = new THREE.LineBasicMaterial({
    vertexColors: true,
    transparent: true,
    opacity: 0.18,
  });

  const linesMesh = new THREE.LineSegments(lineGeo, lineMat);
  scene.add(linesMesh);

  // ── MOUSE PARALLAX ──────────────────────────
  let mouseX = 0, mouseY = 0;
  let targetX = 0, targetY = 0;

  document.addEventListener('mousemove', e => {
    mouseX = (e.clientX / window.innerWidth  - 0.5) * 2;
    mouseY = (e.clientY / window.innerHeight - 0.5) * 2;
  });

  // ── RESIZE ──────────────────────────────────
  window.addEventListener('resize', () => {
    camera.aspect = window.innerWidth / window.innerHeight;
    camera.updateProjectionMatrix();
    renderer.setSize(window.innerWidth, window.innerHeight);
  });

  // ── ANIMATION LOOP ──────────────────────────
  let clock = 0;

  function animate() {
    requestAnimationFrame(animate);
    clock += 0.008;

    // Smooth mouse parallax
    targetX += (mouseX * 0.8 - targetX) * 0.04;
    targetY += (mouseY * 0.6 - targetY) * 0.04;
    camera.position.x = targetX * 2;
    camera.position.y = -targetY * 1.5;
    camera.lookAt(0, 0, 0);

    // Rotate particle system slowly
    particles.rotation.y = clock * 0.04;
    particles.rotation.x = clock * 0.015;

    // Rotate line graph
    linesMesh.rotation.y = clock * 0.04;
    linesMesh.rotation.x = clock * 0.015;

    // Animate each mesh
    meshes.forEach(m => {
      m.rotation.x += m.userData.rotSpeedX;
      m.rotation.y += m.userData.rotSpeedY;
      m.rotation.z += m.userData.rotSpeedZ;
      m.position.y  = m.userData.baseY + Math.sin(clock * m.userData.floatSpeed * 60 + m.userData.phase) * m.userData.floatAmp;
    });

    // Breathe grid
    gridHelper.material.opacity = 0.12 + Math.sin(clock * 0.5) * 0.05;

    renderer.render(scene, camera);
  }

  animate();
})();
