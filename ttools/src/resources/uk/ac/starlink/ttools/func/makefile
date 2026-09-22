
GBINCLASSPATH = GaiaMdbDm-21.0.42.jar:MDBExplorerStandalone.jar
DR4ID = 214025886878973056
BUILT_FILES = XpMerge.csv XpSampling.csv \
              Gaia_DR4_$(DR4ID)-continuous.vot \
              Gaia_DR4_$(DR4ID)-sampled.vot \
              input_subsample.parquet output_subsample.parquet

build: $(BUILT_FILES)

clean:
	rm -rf XpMerge-raw.fits XpSampling-raw.fits ngrid.txt nbp.txt nrp.txt
	rm -f $(BUILT_FILES)

XpMerge-raw.fits: XpMerge.gbin
	stilts -classpath $(GBINCLASSPATH) \
               tpipe in=XpMerge.gbin ifmt=gbin out=$@

ngrid.txt: XpMerge-raw.fits
	stilts tpipe in=XpMerge-raw.fits \
                     cmd='addcol nl size(wavelength)' \
                     cmd='keepcols nl' \
                     ofmt='csv(header=false)' >>$@

nbp.txt: XpSampling-raw.fits ngrid.txt
	stilts tpipe in=XpSampling-raw.fits \
                     cmd='addcol bpn size(BpSamplingMatrix)/'`cat ngrid.txt` \
                     cmd='keepcols bpn' \
                     ofmt='csv(header=false)' \
                     out=$@

nrp.txt: XpSampling-raw.fits ngrid.txt
	stilts tpipe in=XpSampling-raw.fits \
                     cmd='addcol rpn size(RpSamplingMatrix)/'`cat ngrid.txt` \
                     cmd='keepcols rpn' \
                     ofmt='csv(header=false)' \
                     out=$@

XpMerge.csv: XpMerge-raw.fits ngrid.txt
	rm -f $@
	echo -n `stilts tpipe in=XpMerge-raw.fits \
                        cmd='keepcols SolutionId' \
                        ofmt='csv(header=false)'` >>$@
	echo -n , >>$@
	cat ngrid.txt >>$@
	stilts tpipe in=XpMerge-raw.fits \
                     cmd='keepcols wavelength' \
                     cmd='explodecols wavelength' \
                     ofmt='csv(header=false)' >>$@
	stilts tpipe in=XpMerge-raw.fits \
                     cmd='keepcols BpWeight' \
                     cmd='explodecols BpWeight' \
                     ofmt='csv(header=false)' >>$@
	stilts tpipe in=XpMerge-raw.fits \
                     cmd='keepcols RpWeight' \
                     cmd='explodecols RpWeight' \
                     ofmt='csv(header=false)' >>$@

XpSampling-raw.fits: XpSampling.gbin
	stilts -classpath $(GBINCLASSPATH) \
               tpipe in=XpSampling.gbin ifmt=gbin out=$@

XpSampling.csv: XpSampling-raw.fits XpMerge-raw.fits nbp.txt nrp.txt
	rm -f $@
	echo -n `stilts tpipe in=XpSampling-raw.fits \
                        cmd='keepcols SolutionId' \
                        ofmt='csv(header=false)'` >>$@
	echo -n , >>$@
	echo -n `cat ngrid.txt` >>$@
	echo -n , >>$@
	echo -n `cat nbp.txt` >>$@
	echo -n , >>$@
	echo -n `cat nrp.txt` >>$@
	echo >>$@
	stilts tpipe in=XpSampling-raw.fits \
               cmd='addcol nbp '`cat nbp.txt` \
               cmd='repeat '`cat ngrid.txt` \
               cmd='addcol ix (int)$$0' \
               cmd='addcol -shape '`cat nbp.txt`' bprow slice(BpSamplingMatrix,(ix-1)*nbp,ix*nbp)' \
               cmd='keepcols bprow' \
               cmd='explodecols bprow' \
               ofmt='csv(header=false)' >>$@
	stilts tpipe in=XpSampling-raw.fits \
               cmd='addcol nrp '`cat nrp.txt` \
               cmd='repeat '`cat ngrid.txt` \
               cmd='addcol ix (int)$$0' \
               cmd='addcol -shape '`cat nrp.txt`' rprow slice(RpSamplingMatrix,(ix-1)*nrp,ix*nrp)' \
               cmd='keepcols rprow' \
               cmd='explodecols rprow' \
               ofmt='csv(header=false)' >>$@

Gaia_DR4_$(DR4ID)-continuous.vot: input_sample.parquet
	stilts tpipe in=input_sample.parquet \
                     cmd='select source_id==$(DR4ID)L' \
                     ofmt='votable(format=BINARY2)' \
                     out=$@

Gaia_DR4_$(DR4ID)-sampled.vot: output_sample.parquet
	stilts tpipe in=output_sample.parquet \
                     cmd='select source_id==$(DR4ID)L' \
                     ofmt='votable(format=BINARY2)' \
                     out=$@

input_subsample.parquet: input_sample.parquet
	stilts tpipe in=input_sample.parquet \
                     cmd='select indexOf(array(2,9,13),$$0)>=0' \
                     out=$@

output_subsample.parquet: output_sample.parquet
	stilts tpipe in=output_sample.parquet \
                     cmd='select indexOf(array(2,9,13),$$0)>=0' \
                     out=$@

